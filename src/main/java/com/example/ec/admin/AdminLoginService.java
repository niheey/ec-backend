package com.example.ec.admin;

import com.example.ec.common.AccessTokenIssuer;
import com.example.ec.common.InvalidCredentialsException;
import com.example.ec.common.Role;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service // 処理係としてSpringに登録する
public class AdminLoginService {

    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;
    private final AccessTokenIssuer accessTokenIssuer;

    public AdminLoginService(AdminRepository adminRepository, PasswordEncoder passwordEncoder,
            AccessTokenIssuer accessTokenIssuer) {
        this.adminRepository = adminRepository;
        this.passwordEncoder = passwordEncoder;
        this.accessTokenIssuer = accessTokenIssuer;
    }

    public AdminLoginResponse login(AdminLoginRequest request) {
        // 探す：いなければ断る
        Admin admin = adminRepository.findByEmail(request.email())
                .orElseThrow(() -> new InvalidCredentialsException());

        // 確かめる：パスワードが合わなければ断る
        if (!passwordEncoder.matches(request.password(), admin.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        // 渡す：証明書を作って返す
        String accessToken = accessTokenIssuer.issue(admin.getId(), Role.ADMIN);
        return new AdminLoginResponse(accessToken, AccessTokenIssuer.EXPIRES_IN_SECONDS);
    }
}