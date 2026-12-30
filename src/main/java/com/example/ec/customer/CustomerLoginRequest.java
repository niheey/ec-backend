package com.example.ec.customer;

import jakarta.validation.constraints.NotBlank;
import java.util.Locale;

public record CustomerLoginRequest(
        @NotBlank(message = "メールアドレスは必須です") String email,

        @NotBlank(message = "パスワードは必須です") String password) {

    public CustomerLoginRequest {
        if (email != null) {
            email = email.strip().toLowerCase(Locale.ROOT); // 前後の空白を取り、小文字にする
        }
    }
}