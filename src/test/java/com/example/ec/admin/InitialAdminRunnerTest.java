package com.example.ec.admin;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.ec.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
public class InitialAdminRunnerTest {
    @Autowired
    PasswordEncoder passwordEncoder;
    @Autowired
    AdminRepository adminRepository;

    private void runWith(String email, String password) {
        new InitialAdminRunner(email, password, adminRepository, passwordEncoder).run(null);
    }

    @Test
    void 最初の管理者を作る() {
        runWith(" Admin@Example.com ", "admin-password");

        Admin admin = adminRepository.findByEmail("admin@example.com").orElseThrow();
        assertThat(admin.getPasswordHash()).isNotEqualTo("admin-password");
        assertThat(passwordEncoder.matches("admin-password", admin.getPasswordHash())).isTrue();
    }

    @Test
    void 管理者がいれば何もしない() {
        runWith("admin@example.com", "first-password");
        runWith("admin2@example.com", "second-password");

        assertThat(adminRepository.count()).isEqualTo(1);

        Admin admin = adminRepository.findByEmail("admin@example.com").orElseThrow();
        assertThat(admin.getPasswordHash()).isNotEqualTo("first-password");
        assertThat(passwordEncoder.matches("first-password", admin.getPasswordHash())).isTrue();
    }

    @ParameterizedTest
    @CsvSource({
            "'', admin-password", // メールアドレスがない
            "admin@example.com, ''", // パスワードがない
    })
    void 環境変数がなければ作らない(String email, String password) {
        runWith(email, password);

        assertThat(adminRepository.count()).isEqualTo(0);
    }
}
