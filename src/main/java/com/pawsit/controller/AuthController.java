package com.pawsit.controller;

import com.pawsit.common.Result;
import com.pawsit.dto.auth.AuthResponse;
import com.pawsit.dto.auth.CodeLoginRequest;
import com.pawsit.dto.auth.LoginRequest;
import com.pawsit.dto.auth.OauthLoginRequest;
import com.pawsit.dto.auth.RegisterRequest;
import com.pawsit.dto.auth.ResetPasswordRequest;
import com.pawsit.dto.auth.SendCodeRequest;
import com.pawsit.dto.auth.SendCodeResponse;
import com.pawsit.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "01. 认证", description = "邮箱注册登录、验证码、微信/支付宝登录（模拟）")
@SecurityRequirements
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "发送邮箱验证码",
            description = "默认模拟邮件模式，响应中返回 debugCode 并打印日志；配置 MAIL_MOCK=false 与 SMTP 后发送真实邮件")
    @PostMapping("/send-code")
    public Result<SendCodeResponse> sendCode(@Valid @RequestBody SendCodeRequest request) {
        return Result.ok(authService.sendCode(request));
    }

    @Operation(summary = "邮箱 + 密码 + 验证码注册", description = "role 可选 OWNER / PROVIDER，PROVIDER 注册后需管理员审核")
    @PostMapping("/register")
    public Result<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return Result.ok(authService.register(request));
    }

    @Operation(summary = "邮箱 + 密码登录")
    @PostMapping("/login")
    public Result<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return Result.ok(authService.login(request));
    }

    @Operation(summary = "邮箱 + 验证码登录", description = "需先调用 /send-code 发送 LOGIN 场景验证码")
    @PostMapping("/login/code")
    public Result<AuthResponse> codeLogin(@Valid @RequestBody CodeLoginRequest request) {
        return Result.ok(authService.codeLogin(request));
    }

    @Operation(summary = "微信登录（模拟）",
            description = "模拟模式：code 任意非空字符串，同一 code 稳定映射同一账号；首次登录自动注册为宠物主人")
    @PostMapping("/login/wechat")
    public Result<AuthResponse> wechatLogin(@Valid @RequestBody OauthLoginRequest request) {
        return Result.ok(authService.wechatLogin(request));
    }

    @Operation(summary = "支付宝登录（模拟）", description = "与微信登录同理，使用 authCode 映射账号")
    @PostMapping("/login/alipay")
    public Result<AuthResponse> alipayLogin(@Valid @RequestBody OauthLoginRequest request) {
        return Result.ok(authService.alipayLogin(request));
    }

    @Operation(summary = "验证码重置密码", description = "需先发送 RESET 场景验证码；重置成功后旧密码立即失效")
    @PostMapping("/reset-password")
    public Result<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return Result.ok();
    }
}
