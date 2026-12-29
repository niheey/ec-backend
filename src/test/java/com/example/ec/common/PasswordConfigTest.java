package com.example.ec.common;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

class PasswordConfigTest {

    PasswordEncoder encoder = new PasswordConfig().passwordEncoder();

    @Test
    void 同じパスワードでも毎回違うハッシュになる() {
        String hash1 = encoder.encode("password123");
        String hash2 = encoder.encode("password123");

        assertThat(hash1).isNotEqualTo(hash2);
    }

    @Test
    void 正しいパスワードだけが一致する() {
        String hash = encoder.encode("password123");

        assertThat(encoder.matches("password123", hash)).isTrue(); // 正しい
        assertThat(encoder.matches("password124", hash)).isFalse(); // 1文字違い
    }
}
