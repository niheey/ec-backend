package com.example.ec.admin;

import com.example.ec.common.EmailNormalizer;
import jakarta.validation.constraints.NotBlank;

public record AdminLoginRequest(
        @NotBlank(message = "メールアドレスは必須です") String email,

        @NotBlank(message = "パスワードは必須です") String password) {

    public AdminLoginRequest {
        email = EmailNormalizer.normalize(email);
    }
}