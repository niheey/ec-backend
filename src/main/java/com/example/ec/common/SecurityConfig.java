package com.example.ec.common;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
            RestAuthenticationEntryPoint entryPoint, RestAccessDeniedHandler accessDeniedHandler) throws Exception {
        http
                // ① どこを通してよいか
                // 上から順に見て、最初に当てはまった決まりを使う。
                // hasRole = その権限がある人だけ通す / permitAll = 誰でも通す / denyAll = 誰も通さない
                // anyRequest は「残り全部」なので、必ず最後に書く。
                .authorizeHttpRequests(auth -> auth
                        // customers
                        .requestMatchers(HttpMethod.GET, "/customers/me").hasRole(Role.CUSTOMER.name()) // ログインユーザーの確認（証明書も確認）
                        .requestMatchers(HttpMethod.PUT, "/customers/me").hasRole(Role.CUSTOMER.name()) // ログインユーザーの確認（証明書も確認）
                        .requestMatchers(HttpMethod.POST, "/customers/login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/customers/refresh").permitAll() // 有効なaccesstokenを持っていない人が使う
                        .requestMatchers(HttpMethod.POST, "/customers/logout").permitAll() // 有効なaccesstokenを持っていない人が使う場合がある
                        .requestMatchers(HttpMethod.POST, "/customers").permitAll()
                        // admins
                        .requestMatchers(HttpMethod.POST, "/admins/login").permitAll()
                        // products
                        .requestMatchers(HttpMethod.GET, "/products").permitAll()
                        .requestMatchers(HttpMethod.GET, "/products/{id}").permitAll()
                        .requestMatchers(HttpMethod.POST, "/products").hasRole(Role.ADMIN.name()) // 商品の登録
                        .requestMatchers(HttpMethod.PUT, "/products/{id}").hasRole(Role.ADMIN.name()) // 商品の編集
                        // それ以外は拒否（上記に追記し忘れ防止）
                        .anyRequest().denyAll())
                // ② Cookie用の守り（CSRF対策）を外す
                // ブラウザはCookieを自動で送るので、別の悪いサイトから勝手に操作される危険がある。
                // このアプリの証明書はCookieではなくヘッダーで送り、自動では付かないので、この守りは要らない。
                // 外さないと、POSTやPUTが403で断られる。
                .csrf(csrf -> csrf.disable())
                // ③ 番号札（JSESSIONID）を使わない
                // 番号札方式では、「誰がログイン中か」をサーバーが覚えておく。
                // このアプリでは証明書に会員番号が書いてあるので、サーバーは何も覚えない（STATELESS = 状態を持たない）。
                // そのかわり、毎回のリクエストで証明書を見せてもらう。
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // ④ 証明書（JWT）で本人確認をする
                // Authorization: Bearer 〜 で届いた証明書を、JwtConfig の JwtDecoder で確かめる。
                // 本物で期限内なら通し、だめなら entryPoint（RestAuthenticationEntryPoint）が401を返す。
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(Customizer.withDefaults()).authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler));
        return http.build();
    }
}