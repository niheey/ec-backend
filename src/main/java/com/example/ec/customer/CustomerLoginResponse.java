package com.example.ec.customer;

public record CustomerLoginResponse(String accessToken, Long expiresIn, String refreshToken) {
}