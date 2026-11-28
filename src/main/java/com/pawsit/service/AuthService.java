package com.pawsit.service;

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

public interface AuthService {

    SendCodeResponse sendCode(SendCodeRequest request);

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    AuthResponse codeLogin(CodeLoginRequest request);

    AuthResponse wechatLogin(OauthLoginRequest request);

    AuthResponse alipayLogin(OauthLoginRequest request);

    UserVO currentUser();

    UserVO updateProfile(UpdateProfileRequest request);

    void changePassword(ChangePasswordRequest request);

    void resetPassword(ResetPasswordRequest request);
}
