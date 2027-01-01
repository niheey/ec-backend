package com.example.ec.customer;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.ec.TestcontainersConfiguration;
import com.example.ec.common.InvalidRefreshTokenException;
import com.example.ec.customer.auth.RefreshTokenRepository;
import com.example.ec.customer.auth.RefreshTokenService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class) // com.example.ec のほう
@SpringBootTest
// @Transactional は、わざと付けない。revoke 自身の @Transactional を確かめるため
class RefreshTokenRevokeTest {

    // @Autowired で CustomerRepository、RefreshTokenRepository、RefreshTokenService
    @Autowired
    CustomerRepository customerRepository;
    @Autowired
    RefreshTokenRepository refreshTokenRepository;
    @Autowired
    RefreshTokenService refreshTokenService;

    @AfterEach
    void 後片付けをする() {
        // 自動では消えないので、自分で消す
        refreshTokenRepository.deleteAll();
        customerRepository.deleteAll();
    }

    @Test
    void 取り消しがDBに書き込まれる() {
        // 会員を登録 → issue → revoke → verify が例外になる
        Customer customer = customerRepository.save(new Customer("taro@example.com", "dummy"));
        String token = refreshTokenService.issue(customer.getId());

        refreshTokenService.revoke(token);

        assertThatThrownBy(() -> refreshTokenService.verify(token))
                .isInstanceOf(InvalidRefreshTokenException.class);
    }
}