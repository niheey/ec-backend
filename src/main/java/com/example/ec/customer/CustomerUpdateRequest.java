package com.example.ec.customer;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CustomerUpdateRequest(
        @NotBlank(message = "名前は必須です") @Size(max = 100, message = "名前は100文字以内で入力してください") String name) {
    public CustomerUpdateRequest {
        if (name != null) {
            name = name.strip();
        }
    }
}
