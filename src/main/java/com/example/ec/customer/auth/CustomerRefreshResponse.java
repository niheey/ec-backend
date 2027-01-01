package com.example.ec.customer.auth;

public record CustomerRefreshResponse(String accessToken, Long expiresIn) {

}
