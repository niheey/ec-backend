package com.example.ec.customer;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Locale;

public record CustomerCreateRequest(
        @NotBlank(message = "メールアドレスは必須です") @Size(max = 254, message = "メールアドレスは254文字以内で入力してください") @Email(message = "メールアドレスの形が正しくありません") String email,

        @NotNull(message = "パスワードは必須です") @Size(min = 8, max = 64, message = "パスワードは8文字以上64文字以内で入力してください") @Pattern(regexp = "[\\x21-\\x7E]*", message = "パスワードは半角の英数字と記号で入力してください") String password) {

    public CustomerCreateRequest {
        if (email != null) {
            email = email.strip().toLowerCase(Locale.ROOT); // 前後の空白を取り、小文字にする
        }
    }
}