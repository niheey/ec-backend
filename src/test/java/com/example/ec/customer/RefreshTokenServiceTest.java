package com.example.ec.customer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.ec.TestcontainersConfiguration;
import com.example.ec.common.InvalidRefreshTokenException;
import com.example.ec.common.RandomToken;
import com.example.ec.customer.auth.RefreshToken;
import com.example.ec.customer.auth.RefreshTokenRepository;
import com.example.ec.customer.auth.RefreshTokenService;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc // MockMvcを使えるようにする
@Transactional
public class RefreshTokenServiceTest {

    @Autowired
    CustomerRepository customerRepository;

    @Autowired
    RefreshTokenRepository refreshTokenRepository;

    @Autowired
    RefreshTokenService refreshTokenService;

    @Autowired
    JdbcClient jdbcClient;

    Customer customer;

    @BeforeEach
    void 会員を登録しておく() {
        customer = customerRepository.save(new Customer("taro@example.com", "dummy"));
    }

    @Test
    void トークンはハッシュにして保存する() {
        String token = refreshTokenService.issue(customer.getId());

        String savedHash = jdbcClient.sql("SELECT token_hash FROM refresh_tokens WHERE customer_id = :id")
                .param("id", customer.getId())
                .query(String.class).single();

        assertThat(savedHash).isNotEqualTo(token); // そのままの形ではない
        assertThat(savedHash).isEqualTo(RandomToken.hash(token)); // ハッシュになっている
    }

    @Test
    void 使えるトークンなら会員の番号を返す() {
        String token = refreshTokenService.issue(customer.getId());
        Long id = refreshTokenService.verify(token);

        assertThat(id).isEqualTo(customer.getId());
    }

    @Test
    void でたらめなトークンは断る() {
        assertThatThrownBy(() -> refreshTokenService.verify("dummy-token"))
                .isInstanceOf(InvalidRefreshTokenException.class);
    }

    @Test
    void 期限切れのトークンは断る() {
        refreshTokenRepository.save(
                new RefreshToken(customer.getId(), RandomToken.hash("expired-token"), Instant.now().minusSeconds(1)));

        assertThatThrownBy(() -> refreshTokenService.verify("expired-token"))
                .isInstanceOf(InvalidRefreshTokenException.class);
    }

    @Test
    void 取り消したトークンは断る() {
        String token = refreshTokenService.issue(customer.getId());

        refreshTokenService.revoke(token);

        assertThatThrownBy(() -> refreshTokenService.verify(token))
                .isInstanceOf(InvalidRefreshTokenException.class);
    }

    @Test
    void 片方を取り消してももう片方は使える() {
        String pcToken = refreshTokenService.issue(customer.getId());
        String mobileToken = refreshTokenService.issue(customer.getId());

        refreshTokenService.revoke(mobileToken);

        assertThat(refreshTokenService.verify(pcToken)).isEqualTo(customer.getId());
    }

    @Test
    void でたらめなトークンを取り消してもエラーにならない() {
        // エラーにならないことの確認なのでこれだけでOK
        refreshTokenService.revoke("dummy-token");
    }
}
