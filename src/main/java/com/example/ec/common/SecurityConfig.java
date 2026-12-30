package com.example.ec.common;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
            RestAuthenticationEntryPoint entryPoint) throws Exception {
        http
                // ① どこを通してよいか
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/customers/me").authenticated()
                        .anyRequest().permitAll())
                // ② Cookie用の守りを外す
                .csrf(csrf -> csrf.disable())
                // ③ 番号札（JSESSIONID）を使わない
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // ④ 証明書（JWT）で本人確認をする
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(Customizer.withDefaults()).authenticationEntryPoint(entryPoint));
        return http.build();
    }
}