package com.example.ec.customer.auth;

import com.example.ec.common.EmailNormalizer;
import jakarta.validation.constraints.NotBlank;

public record CustomerLoginRequest(
        @NotBlank(message = "メールアドレスは必須です") String email,

        @NotBlank(message = "パスワードは必須です") String password) {

    public CustomerLoginRequest {
        email = EmailNormalizer.normalize(email);
    }
}