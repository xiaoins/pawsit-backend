package com.pawsit.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pawsit.common.BusinessException;
import com.pawsit.common.enums.EmailScene;
import com.pawsit.config.AppProperties;
import com.pawsit.dto.auth.SendCodeResponse;
import com.pawsit.entity.VerificationCode;
import com.pawsit.mapper.VerificationCodeMapper;
import com.pawsit.service.CodeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class CodeServiceImpl implements CodeService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final VerificationCodeMapper codeMapper;
    private final AppProperties appProperties;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Override
    public SendCodeResponse sendCode(String account, EmailScene scene) {
        String target = normalize(account);
        boolean email = isEmail(target);
        LocalDateTime now = LocalDateTime.now();
        long interval = email
                ? appProperties.getMail().getResendIntervalSeconds()
                : appProperties.getSms().getResendIntervalSeconds();
        long expireSeconds = email
                ? appProperties.getMail().getExpireSeconds()
                : appProperties.getSms().getExpireSeconds();

        VerificationCode last = codeMapper.selectOne(new LambdaQueryWrapper<VerificationCode>()
                .eq(VerificationCode::getChannel, channelOf(target))
                .eq(VerificationCode::getTarget, target)
                .eq(VerificationCode::getScene, scene.name())
                .orderByDesc(VerificationCode::getId)
                .last("LIMIT 1"));
        if (last != null && last.getCreateTime() != null
                && last.getCreateTime().plusSeconds(interval).isAfter(now)) {
            throw new BusinessException("验证码发送过于频繁，请 " + interval + " 秒后再试");
        }

        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        VerificationCode record = new VerificationCode();
        record.setChannel(channelOf(target));
        record.setTarget(target);
        record.setCode(code);
        record.setScene(scene.name());
        record.setExpireTime(now.plusSeconds(expireSeconds));
        record.setUsed(0);
        record.setCreateTime(now);
        codeMapper.insert(record);

        SendCodeResponse response = new SendCodeResponse();
        response.setExpireSeconds(expireSeconds);
        response.setChannel(channelOf(target));

        if (!email) {
            log.info("[短信模拟] 手机号 {} 场景 {} 验证码 {}", target, scene.name(), code);
            response.setDebugCode(code);
            response.setTip("当前为模拟短信模式，验证码已直接返回；手机号短信通道暂未接入服务商");
            return response;
        }

        if (appProperties.getMail().isMock()) {
            log.info("[邮件模拟] 邮箱 {} 场景 {} 验证码 {}", target, scene.name(), code);
            response.setDebugCode(code);
            response.setTip("当前为模拟邮件模式，验证码已直接返回；配置 MAIL_MOCK=false 后将通过 SMTP 发送真实邮件");
            return response;
        }

        sendMail(target, scene, code, expireSeconds);
        response.setTip("验证码已发送至邮箱，请查收（注意垃圾箱）");
        return response;
    }

    @Override
    public void verifyCode(String account, EmailScene scene, String code) {
        String target = normalize(account);
        VerificationCode record = codeMapper.selectOne(new LambdaQueryWrapper<VerificationCode>()
                .eq(VerificationCode::getChannel, channelOf(target))
                .eq(VerificationCode::getTarget, target)
                .eq(VerificationCode::getScene, scene.name())
                .eq(VerificationCode::getUsed, 0)
                .orderByDesc(VerificationCode::getId)
                .last("LIMIT 1"));
        if (record == null || record.getExpireTime().isBefore(LocalDateTime.now())) {
            throw new BusinessException("验证码已过期，请重新获取");
        }
        if (!record.getCode().equals(code)) {
            throw new BusinessException("验证码不正确");
        }
        record.setUsed(1);
        codeMapper.updateById(record);
    }

    private void sendMail(String email, EmailScene scene, String code, long expireSeconds) {
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null) {
            throw new BusinessException("未配置邮件服务器，请设置 spring.mail.host");
        }
        String from = StringUtils.hasText(appProperties.getMail().getFrom())
                ? appProperties.getMail().getFrom() : mailUsername;
        if (!StringUtils.hasText(from)) {
            throw new BusinessException("未配置发件邮箱，请设置 MAIL_FROM 或 MAIL_USERNAME");
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(email);
        message.setSubject("爪伴 PawSit 验证码");
        message.setText("你好！\n\n" + scene.getDescription() + "验证码：" + code
                + "\n有效期 " + (expireSeconds / 60) + " 分钟，请勿泄露给他人。\n\n"
                + "如果这不是你本人的操作，请忽略本邮件。\n\n—— 爪伴 PawSit");
        try {
            sender.send(message);
            log.info("验证码邮件已发送至 {}", email);
        } catch (MailException e) {
            log.error("验证码邮件发送失败：{}", e.getMessage());
            throw new BusinessException("验证码邮件发送失败，请稍后重试");
        }
    }

    private boolean isEmail(String account) {
        return account.contains("@");
    }

    private String channelOf(String account) {
        return isEmail(account) ? "EMAIL" : "PHONE";
    }

    private String normalize(String account) {
        if (account == null) {
            return "";
        }
        String value = account.trim();
        return isEmail(value) ? value.toLowerCase(Locale.ROOT) : value;
    }
}
