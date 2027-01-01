package com.example.ec.customer.auth;

import com.example.ec.common.AccessTokenIssuer;
import com.example.ec.common.InvalidCredentialsException;
import com.example.ec.common.Role;
import com.example.ec.customer.Customer;
import com.example.ec.customer.CustomerRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service // 処理係としてSpringに登録する
public class CustomerLoginService {

    private final RefreshTokenService refreshTokenService;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final AccessTokenIssuer accessTokenIssuer;

    private static final long ACCESS_TOKEN_SECONDS = 15 * 60; // customer は refresh token があるので短くする

    public CustomerLoginService(CustomerRepository customerRepository, PasswordEncoder passwordEncoder,
            AccessTokenIssuer accessTokenIssuer, RefreshTokenService refreshTokenService) {
        this.customerRepository = customerRepository;
        this.passwordEncoder = passwordEncoder;
        this.accessTokenIssuer = accessTokenIssuer;
        this.refreshTokenService = refreshTokenService;
    }

    public CustomerLoginResponse login(CustomerLoginRequest request) {
        // 探す：いなければ断る
        Customer customer = customerRepository.findByEmail(request.email())
                .orElseThrow(() -> new InvalidCredentialsException());

        // 確かめる：パスワードが合わなければ断る
        if (!passwordEncoder.matches(request.password(), customer.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        // 渡す：証明書を作って返す
        String accessToken = accessTokenIssuer.issue(customer.getId(), Role.CUSTOMER, ACCESS_TOKEN_SECONDS);
        String refreshToken = refreshTokenService.issue(customer.getId());
        return new CustomerLoginResponse(accessToken, ACCESS_TOKEN_SECONDS, refreshToken);
    }

    public CustomerRefreshResponse refresh(CustomerRefreshRequest customerRefreshRequest) {
        Long customerId = refreshTokenService.verify(customerRefreshRequest.refreshToken());
        String accessToken = accessTokenIssuer.issue(customerId, Role.CUSTOMER, ACCESS_TOKEN_SECONDS);
        return new CustomerRefreshResponse(accessToken, ACCESS_TOKEN_SECONDS);
    }

    public void logout(CustomerLogoutRequest customerLogoutRequest) {
        refreshTokenService.revoke(customerLogoutRequest.refreshToken());
    }
}