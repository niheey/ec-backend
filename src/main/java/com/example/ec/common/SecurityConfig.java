package com.example.ec.common;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // ① どこを通してよいか
                .authorizeHttpRequests(auth -> auth
                        .anyRequest().permitAll())
                // ② Cookie用の守りを外す
                .csrf(csrf -> csrf.disable())
                // ③ 番号札（JSESSIONID）を使わない
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        return http.build();
    }
}