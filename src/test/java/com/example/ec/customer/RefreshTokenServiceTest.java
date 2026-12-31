package com.example.ec.customer;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.ec.TestcontainersConfiguration;
import com.example.ec.common.RandomToken;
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
    RefreshTokenService refreshTokenService;

    @Autowired
    JdbcClient jdbcClient;

    @Test
    void トークンはハッシュにして保存する() {
        // 会員がいないと、外部キーで断られる
        Customer customer = customerRepository.save(new Customer("taro@example.com", "dummy"));

        String token = refreshTokenService.issue(customer.getId());

        String savedHash = jdbcClient.sql("SELECT token_hash FROM refresh_tokens WHERE customer_id = :id")
                .param("id", customer.getId())
                .query(String.class).single();

        assertThat(savedHash).isNotEqualTo(token); // そのままの形ではない
        assertThat(savedHash).isEqualTo(RandomToken.hash(token)); // ハッシュになっている
    }
}
