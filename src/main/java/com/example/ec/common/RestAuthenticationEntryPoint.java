package com.example.ec.common;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerExceptionResolver;

@Component // ServiceでもControllerでもない部品。AccessTokenIssuer と同じ印
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final HandlerExceptionResolver resolver;
    private final BearerTokenAuthenticationEntryPoint bearer = new BearerTokenAuthenticationEntryPoint();

    public RestAuthenticationEntryPoint(
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) {
        this.resolver = resolver;
    }

    /**
     * この関数を作っておくと、認証失敗時に呼んでくれる。
     * （Javaでは関数だけを渡す代わりに、決まった名前のメソッドを持つクラスを作って渡す。）
     */
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException e) {
        // 401エラーレスポンスには「何を見せれば通れるか」の情報が必要。「Bearerの証明書が必要です」を伝える処理。
        bearer.commence(request, response, e);

        // GlobalExceptionHandler で ExceptionHandler を使って登録した handler を呼び出す
        resolver.resolveException(request, response, null, e);
    }
}