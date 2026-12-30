package com.example.ec.common;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerExceptionResolver;

@Component // ServiceでもControllerでもない部品。AccessTokenIssuer と同じ印
public class RestAccessDeniedHandler implements AccessDeniedHandler {

    private final HandlerExceptionResolver resolver;
    private final BearerTokenAccessDeniedHandler bearer = new BearerTokenAccessDeniedHandler();

    public RestAccessDeniedHandler(
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) {
        this.resolver = resolver;
    }

    /**
     * この関数を作っておくと、認可失敗時に呼んでくれる。
     * （Javaでは関数だけを渡す代わりに、決まった名前のメソッドを持つクラスを作って渡す。）
     */
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
            AccessDeniedException e) {
        // 403エラーレスポンスには権限が足りないことを、ヘッダーでも伝えることが必要。「権限が足りません」を伝える処理。
        bearer.handle(request, response, e);

        // GlobalExceptionHandler で ExceptionHandler を使って登録した handler を呼び出す
        resolver.resolveException(request, response, null, e);
    }
}