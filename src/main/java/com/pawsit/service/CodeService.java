package com.pawsit.service;

import com.pawsit.common.enums.EmailScene;
import com.pawsit.dto.auth.SendCodeResponse;

public interface CodeService {

    /**
     * 邮箱走真实/模拟邮件；手机号暂时固定为模拟短信。
     */
    SendCodeResponse sendCode(String account, EmailScene scene);

    void verifyCode(String account, EmailScene scene, String code);
}
