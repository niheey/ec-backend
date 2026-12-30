package com.example.ec.customer;

public class EmailAlreadyExistsException extends RuntimeException {

    public EmailAlreadyExistsException() {
        super("このメールアドレスは登録済みです");
    }
}
