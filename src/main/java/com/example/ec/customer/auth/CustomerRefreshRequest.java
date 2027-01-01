package com.example.ec.customer.auth;

import jakarta.validation.constraints.NotBlank;

public record CustomerRefreshRequest(
        @NotBlank(message = "リフレッシュトークンは必須です") String refreshToken) {

}
