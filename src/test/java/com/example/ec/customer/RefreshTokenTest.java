package com.example.ec.customer;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.ec.customer.auth.RefreshToken;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class RefreshTokenTest {

    Instant expiresAt = Instant.parse("2027-01-14T00:00:00Z");
    RefreshToken token = new RefreshToken(1L, "dummy-hash", expiresAt);

    @Test
    void 期限より前なら使える() {
        assertThat(token.isUsable(expiresAt.minusSeconds(1))).isTrue();
    }

    @Test
    void 期限ちょうどからは使えない() {
        assertThat(token.isUsable(expiresAt)).isFalse();
        assertThat(token.isUsable(expiresAt.plusSeconds(1))).isFalse();
    }
}
