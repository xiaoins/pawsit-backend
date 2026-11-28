package com.pawsit.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pawsit.common.BusinessException;
import com.pawsit.common.UserContext;
import com.pawsit.common.enums.AuditStatus;
import com.pawsit.common.enums.EmailScene;
import com.pawsit.common.enums.UserRole;
import com.pawsit.dto.auth.AuthResponse;
import com.pawsit.dto.auth.ChangePasswordRequest;
import com.pawsit.dto.auth.CodeLoginRequest;
import com.pawsit.dto.auth.LoginRequest;
import com.pawsit.dto.auth.OauthLoginRequest;
import com.pawsit.dto.auth.RegisterRequest;
import com.pawsit.dto.auth.ResetPasswordRequest;
import com.pawsit.dto.auth.SendCodeRequest;
import com.pawsit.dto.auth.SendCodeResponse;
import com.pawsit.dto.auth.UpdateProfileRequest;
import com.pawsit.dto.auth.UserVO;
import com.pawsit.dto.provider.ProviderProfileVO;
import com.pawsit.entity.ProviderProfile;
import com.pawsit.entity.SysUser;
import com.pawsit.mapper.ProviderProfileMapper;
import com.pawsit.mapper.SysUserMapper;
import com.pawsit.security.JwtUtil;
import com.pawsit.service.AuthService;
import com.pawsit.service.CodeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final SysUserMapper sysUserMapper;
    private final ProviderProfileMapper providerProfileMapper;
    private final CodeService codeService;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    @Override
    public SendCodeResponse sendCode(SendCodeRequest request) {
        String account = normalize(request.getAccount());
        EmailScene scene;
        try {
            scene = EmailScene.from(request.getScene());
        } catch (IllegalArgumentException e) {
            throw new BusinessException(e.getMessage());
        }
        SysUser existing = findByAccount(account);
        if (scene == EmailScene.REGISTER && existing != null) {
            throw new BusinessException("该手机号/邮箱已注册，请直接登录");
        }
        if (scene != EmailScene.REGISTER && existing == null) {
            throw new BusinessException("该手机号/邮箱尚未注册");
        }
        return codeService.sendCode(account, scene);
    }

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String account = normalize(request.getAccount());
        if (findByAccount(account) != null) {
            throw new BusinessException("该手机号/邮箱已注册，请直接登录");
        }
        codeService.verifyCode(account, EmailScene.REGISTER, request.getCode());

        UserRole role = StringUtils.hasText(request.getRole())
                ? UserRole.from(request.getRole()) : UserRole.OWNER;
        if (role == UserRole.ADMIN) {
            throw new BusinessException("不允许注册管理员账号");
        }

        SysUser user = new SysUser();
        if (isEmail(account)) {
            user.setEmail(account);
        } else {
            user.setPhone(account);
        }
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setNickname(StringUtils.hasText(request.getNickname())
                ? request.getNickname() : defaultNickname(account));
        user.setRole(role.name());
        user.setStatus(1);
        sysUserMapper.insert(user);

        if (role == UserRole.PROVIDER) {
            ProviderProfile profile = new ProviderProfile();
            profile.setUserId(user.getId());
            profile.setExperienceYears(0);
            profile.setAuditStatus(AuditStatus.PENDING.name());
            profile.setRatingAvg(new BigDecimal("5.0"));
            profile.setRatingCount(0);
            profile.setOrderCount(0);
            providerProfileMapper.insert(profile);
        }
        return loginResponse(user);
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        String account = normalize(request.getAccount());
        SysUser user = findByAccount(account);
        if (user == null) {
            throw new BusinessException("账号或密码错误");
        }
        if (!StringUtils.hasText(user.getPassword())) {
            throw new BusinessException("该账号为第三方登录账号，请使用微信/支付宝登录");
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException("账号或密码错误");
        }
        ensureEnabled(user);
        return loginResponse(user);
    }

    @Override
    public AuthResponse codeLogin(CodeLoginRequest request) {
        String account = normalize(request.getAccount());
        SysUser user = findByAccount(account);
        if (user == null) {
            throw new BusinessException("该手机号/邮箱尚未注册");
        }
        ensureEnabled(user);
        codeService.verifyCode(account, EmailScene.LOGIN, request.getCode());
        return loginResponse(user);
    }

    @Override
    @Transactional
    public AuthResponse wechatLogin(OauthLoginRequest request) {
        return oauthLogin("wx", "微信用户", request, true);
    }

    @Override
    @Transactional
    public AuthResponse alipayLogin(OauthLoginRequest request) {
        return oauthLogin("ali", "支付宝用户", request, false);
    }

    @Override
    public UserVO currentUser() {
        SysUser user = sysUserMapper.selectById(UserContext.userId());
        if (user == null) {
            throw new BusinessException(401, "用户不存在");
        }
        return toUserVO(user);
    }

    @Override
    public UserVO updateProfile(UpdateProfileRequest request) {
        SysUser user = sysUserMapper.selectById(UserContext.userId());
        if (user == null) {
            throw new BusinessException(401, "用户不存在");
        }
        if (StringUtils.hasText(request.getNickname())) {
            user.setNickname(request.getNickname());
        }
        if (request.getAvatar() != null) {
            user.setAvatar(request.getAvatar());
        }
        sysUserMapper.updateById(user);
        return toUserVO(user);
    }

    @Override
    public void changePassword(ChangePasswordRequest request) {
        SysUser user = sysUserMapper.selectById(UserContext.userId());
        if (user == null) {
            throw new BusinessException(401, "用户不存在");
        }
        if (!StringUtils.hasText(user.getPassword())
                || !passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new BusinessException("原密码不正确");
        }
        if (request.getOldPassword().equals(request.getNewPassword())) {
            throw new BusinessException("新密码不能与原密码相同");
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        sysUserMapper.updateById(user);
    }

    @Override
    public void resetPassword(ResetPasswordRequest request) {
        String account = normalize(request.getAccount());
        SysUser user = findByAccount(account);
        if (user == null) {
            throw new BusinessException("该手机号/邮箱尚未注册");
        }
        codeService.verifyCode(account, EmailScene.RESET, request.getCode());
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        sysUserMapper.updateById(user);
    }

    private AuthResponse oauthLogin(String platformPrefix, String defaultNickname,
                                    OauthLoginRequest request, boolean wechat) {
        String openid = platformPrefix + "_" + md5(request.getCode()).substring(0, 24);
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (wechat) {
            wrapper.eq(SysUser::getWxOpenid, openid);
        } else {
            wrapper.eq(SysUser::getAliOpenid, openid);
        }
        SysUser user = sysUserMapper.selectOne(wrapper);
        if (user == null) {
            user = new SysUser();
            user.setNickname(StringUtils.hasText(request.getNickname())
                    ? request.getNickname() : defaultNickname + (1000 + RANDOM.nextInt(9000)));
            user.setAvatar(request.getAvatar());
            user.setRole(UserRole.OWNER.name());
            user.setStatus(1);
            if (wechat) {
                user.setWxOpenid(openid);
            } else {
                user.setAliOpenid(openid);
            }
            sysUserMapper.insert(user);
            log.info("[OAuth 模拟] 自动注册用户 {}，openid={}", user.getId(), openid);
        }
        ensureEnabled(user);
        return loginResponse(user);
    }

    private AuthResponse loginResponse(SysUser user) {
        String token = jwtUtil.generate(user.getId(), user.getRole(), user.getNickname());
        return new AuthResponse(token, "Bearer", jwtUtil.getExpireSeconds(), toUserVO(user));
    }

    private UserVO toUserVO(SysUser user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setEmail(user.getEmail());
        vo.setPhone(user.getPhone());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setRole(user.getRole());
        UserRole role = UserRole.from(user.getRole());
        vo.setRoleText(role.getDescription());
        vo.setStatus(user.getStatus());
        vo.setCreateTime(user.getCreateTime());
        if (role == UserRole.PROVIDER) {
            ProviderProfile profile = providerProfileMapper.selectOne(new LambdaQueryWrapper<ProviderProfile>()
                    .eq(ProviderProfile::getUserId, user.getId()));
            if (profile != null) {
                vo.setProvider(toProfileVO(profile));
            }
        }
        return vo;
    }

    private ProviderProfileVO toProfileVO(ProviderProfile profile) {
        ProviderProfileVO vo = new ProviderProfileVO();
        vo.setUserId(profile.getUserId());
        vo.setRealName(profile.getRealName());
        vo.setIdCard(profile.getIdCard());
        vo.setExperienceYears(profile.getExperienceYears());
        vo.setIntro(profile.getIntro());
        vo.setCertifications(profile.getCertifications());
        vo.setServiceArea(profile.getServiceArea());
        vo.setAuditStatus(profile.getAuditStatus());
        vo.setAuditRemark(profile.getAuditRemark());
        vo.setRatingAvg(profile.getRatingAvg());
        vo.setRatingCount(profile.getRatingCount());
        vo.setOrderCount(profile.getOrderCount());
        return vo;
    }

    private void ensureEnabled(SysUser user) {
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(403, "账号已被禁用，请联系管理员");
        }
    }

    private SysUser findByAccount(String account) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (isEmail(account)) {
            wrapper.eq(SysUser::getEmail, account);
        } else {
            wrapper.eq(SysUser::getPhone, account);
        }
        return sysUserMapper.selectOne(wrapper);
    }

    private boolean isEmail(String account) {
        return account.contains("@");
    }

    private String normalize(String account) {
        if (account == null) {
            return "";
        }
        String value = account.trim();
        return isEmail(value) ? value.toLowerCase(Locale.ROOT) : value;
    }

    private String defaultNickname(String account) {
        if (isEmail(account)) {
            int at = account.indexOf('@');
            String prefix = at > 0 ? account.substring(0, at) : account;
            return prefix.length() > 30 ? prefix.substring(0, 30) : prefix;
        }
        return "用户" + account.substring(Math.max(0, account.length() - 4));
    }

    private String md5(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("MD5");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
