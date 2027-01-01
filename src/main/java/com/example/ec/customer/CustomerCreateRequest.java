package com.example.ec.customer;

import com.example.ec.common.EmailNormalizer;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CustomerCreateRequest(
        @NotBlank(message = "メールアドレスは必須です") @Size(max = 254, message = "メールアドレスは254文字以内で入力してください") @Email(message = "メールアドレスの形が正しくありません") String email,

        @NotNull(message = "パスワードは必須です") @Size(min = 8, max = 64, message = "パスワードは8文字以上64文字以内で入力してください") @Pattern(regexp = "[\\x21-\\x7E]*", message = "パスワードは半角の英数字と記号で入力してください") String password,

        @NotBlank(message = "名前は必須です") @Size(max = 100, message = "名前は100文字以内で入力してください") String name) {

    public CustomerCreateRequest {
        email = EmailNormalizer.normalize(email);
        if (name != null) {
            name = name.strip();
        }
    }
}