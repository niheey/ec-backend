package com.example.ec.common;

import com.example.ec.customer.EmailAlreadyExistsException;
import com.example.ec.product.ProductNotFoundException;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tools.jackson.databind.DatabindException;

@RestControllerAdvice // 全Controllerの例外を受け付ける係、という印
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    // 400 JSONを、Javaの型に変換できなかったとき（@Valid のチェックより前）
    // 例1：{"price": "abc"} 型が合わない → どの項目か分かるので、errors を付ける
    // 例2：{"name": "みかん", JSONが壊れている → どの項目か分からないので、errors は付けない
    // 最初の1つで変換が止まるので、間違いがいくつあっても、返すのは1つだけ。
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {

        ProblemDetail body = ProblemDetail.forStatusAndDetail(status, "入力内容に誤りがあります");

        // どの項目で失敗したか分かるときだけ、errors を付ける
        if (e.getCause() instanceof DatabindException cause && !cause.getPath().isEmpty()) {
            String field = cause.getPath().getLast().getPropertyName();
            body.setProperty("errors", List.of(new FieldErrorResponse(field, "正しい形式で入力してください")));
        }

        return handleExceptionInternal(e, body, headers, status, request);
    }

    // 400 Javaの型に入れたあと、@Valid のチェックで決まりに合わなかったとき
    // 例1：{"name": "", "price": -1} 型は合っているが、値がだめ → 間違いをまとめて errors に入れる
    // 例2：GET /products?page=abc URLの値は、型が合わないときもここに来る（文章は toMessage で決める）
    @Override // 親のメソッドを差し替える、という印
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {

        List<FieldErrorResponse> errors = e.getBindingResult().getFieldErrors() // 間違いの一覧
                .stream()
                .map(error -> new FieldErrorResponse(error.getField(), toMessage(error)))
                .toList();

        ProblemDetail body = e.getBody(); // Springが作った返事をもらう
        body.setDetail("入力内容に誤りがあります"); // 説明の文章を差し替える
        body.setProperty("errors", errors); // 項目を1つ足す

        return handleExceptionInternal(e, body, headers, status, request); // 返す（定型文）
    }

    // 401
    @ExceptionHandler(AuthenticationException.class) // この例外が来たら、下のメソッドを呼ぶ
    public ProblemDetail handleAuthentication(AuthenticationException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "ログインが必要です");
    }

    // 401
    @ExceptionHandler(InvalidCredentialsException.class) // この例外が来たら、下のメソッドを呼ぶ
    public ProblemDetail handleInvalidCredentials(InvalidCredentialsException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, e.getMessage());
    }

    // 401
    @ExceptionHandler(InvalidRefreshTokenException.class) // この例外が来たら、下のメソッドを呼ぶ
    public ProblemDetail handleInvalidRefreshToken(InvalidRefreshTokenException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, e.getMessage());
    }

    // 403
    @ExceptionHandler(AccessDeniedException.class) // この例外が来たら、下のメソッドを呼ぶ
    public ProblemDetail handleAccessDenied(AccessDeniedException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "この操作をする権限がありません");
    }

    // 404
    @ExceptionHandler(ProductNotFoundException.class) // この例外が来たら、下のメソッドを呼ぶ
    public ProblemDetail handleProductNotFound(ProductNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    // 409
    @ExceptionHandler(EmailAlreadyExistsException.class) // この例外が来たら、下のメソッドを呼ぶ
    public ProblemDetail handleEmailAlreadyExists(EmailAlreadyExistsException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    // 500
    @ExceptionHandler(Exception.class) // ほかの担当がいない例外を、全部受け取る
    public ProblemDetail handleUnexpected(Exception e) {
        logger.error("想定外のエラーが発生しました", e); // 原因をログに残す
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
                "時間をおいて、もう一度お試しください");
    }

    private String toMessage(FieldError error) {
        if (error.isBindingFailure()) {
            return "正しい形式で入力してください";
        }
        return error.getDefaultMessage();
    }
}