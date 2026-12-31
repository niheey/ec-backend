package com.example.ec.common;

public class InvalidRefreshTokenException extends RuntimeException {

    public InvalidRefreshTokenException() {
        super("ログインし直してください");
    }
}