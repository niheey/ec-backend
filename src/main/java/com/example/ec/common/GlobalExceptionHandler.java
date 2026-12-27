package com.example.ec.common;

import com.example.ec.product.ProductNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice // 全Controllerの例外を受け付ける係、という印
public class GlobalExceptionHandler {

    @ExceptionHandler(ProductNotFoundException.class) // この例外が来たら、下のメソッドを呼ぶ
    public ProblemDetail handleProductNotFound(ProductNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }
}