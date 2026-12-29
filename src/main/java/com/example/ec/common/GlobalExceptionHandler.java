package com.example.ec.common;

import com.example.ec.product.ProductNotFoundException;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice // 全Controllerの例外を受け付ける係、という印
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(ProductNotFoundException.class) // この例外が来たら、下のメソッドを呼ぶ
    public ProblemDetail handleProductNotFound(ProductNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @Override // 親のメソッドを差し替える、という印
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {

        List<FieldErrorResponse> errors = e.getBindingResult().getFieldErrors() // 間違いの一覧
                .stream()
                .map(error -> new FieldErrorResponse(error.getField(), error.getDefaultMessage()))
                .toList();

        ProblemDetail body = e.getBody(); // Springが作った返事をもらう
        body.setDetail("入力内容に誤りがあります"); // 説明の文章を差し替える
        body.setProperty("errors", errors); // 項目を1つ足す

        return handleExceptionInternal(e, body, headers, status, request); // 返す（定型文）
    }
}