package com.example.ec.customer.auth;

public record CustomerLoginResponse(String accessToken, Long expiresIn, String refreshToken) {
}