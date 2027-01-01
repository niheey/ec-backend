package com.example.ec.customer;

import jakarta.validation.constraints.NotBlank;

public record CustomerLogoutRequest(
        @NotBlank(message = "リフレッシュトークンは必須です") String refreshToken) {
}
