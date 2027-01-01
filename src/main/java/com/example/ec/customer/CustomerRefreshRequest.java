package com.example.ec.customer;

import jakarta.validation.constraints.NotBlank;

public record CustomerRefreshRequest(
        @NotBlank(message = "リフレッシュトークンは必須です") String refreshToken) {

}
