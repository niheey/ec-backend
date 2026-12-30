package com.example.ec.admin;

import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class InitialAdminRunner implements ApplicationRunner {

    private final String email;
    private final String password;
    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;
    private static final Logger logger = LoggerFactory.getLogger(InitialAdminRunner.class);

    public InitialAdminRunner(
            @Value("${app.admin.email}") String email,
            @Value("${app.admin.password}") String password,
            AdminRepository adminRepository,
            PasswordEncoder passwordEncoder) {
        // 変数に入れる
        this.email = email;
        this.password = password;
        this.adminRepository = adminRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {

        // 管理者が1人でもいれば、何もしない
        if (adminRepository.count() > 0) {
            return;
        }

        // 環境変数がなければ、何もしない
        if (email.isBlank() || password.isBlank()) {
            logger.warn("ADMIN_EMAIL, ADMIN_PASSWORD が .env にないため、最初の管理人が作られませんでした。README.md を見てください。"); // 原因をログに残す
            return;
        }

        // 作る
        String normalizedEmail = email.strip().toLowerCase(Locale.ROOT);
        String passwordHash = passwordEncoder.encode(password);
        adminRepository.save(new Admin(normalizedEmail, passwordHash));
        logger.info("最初の管理者を作りました");
    }
}