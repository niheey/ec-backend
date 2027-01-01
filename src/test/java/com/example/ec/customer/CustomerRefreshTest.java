package com.example.ec.customer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.ec.TestcontainersConfiguration;
import com.example.ec.common.RandomToken;
import com.example.ec.customer.auth.RefreshToken;
import com.example.ec.customer.auth.RefreshTokenRepository;
import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc // MockMvcを使えるようにする
@Transactional
public class CustomerRefreshTest {
    @Autowired
    MockMvc mockMvc;
    @Autowired
    CustomerRepository customerRepository;
    @Autowired
    RefreshTokenRepository refreshTokenRepository;

    @BeforeEach
    void 会員を登録しておく() throws Exception {
        mockMvc.perform(post("/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "taro@example.com", "password": "password123"}
                        """))
                .andExpect(status().isCreated());
    }

    // テスト用関数: ログインして、リフレッシュトークンを受け取る
    private String loginAndGetRefreshToken() throws Exception {
        String body = mockMvc.perform(post("/customers/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "taro@example.com", "password": "password123"}
                        """))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        return JsonPath.read(body, "$.refreshToken");
    }

    // テスト用関数: トークンを送る。refresh と logout の両方で使う
    private ResultActions postToken(String url, String refreshToken) throws Exception {
        return mockMvc.perform(post(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"refreshToken": "%s"}
                        """.formatted(refreshToken)));
    }

    // テスト用関数: 断られることを確かめて、返事の中身を返す
    private String rejectedBody(String refreshToken) throws Exception {
        return postToken("/customers/refresh", refreshToken)
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void リフレッシュトークンで新しいアクセストークンをもらえる() throws Exception {
        String refreshToken = loginAndGetRefreshToken();

        String body = postToken("/customers/refresh", refreshToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expiresIn").value(15 * 60))
                .andReturn().getResponse().getContentAsString();
        String accessToken = JsonPath.read(body, "$.accessToken");

        // 新しいアクセストークンで、/customers/me を呼べることを確かめる
        mockMvc.perform(get("/customers/me")
                .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("taro@example.com"));
    }

    @Test
    void ログアウトしたら更新できない() throws Exception {
        // 1. ログインする
        String refreshToken = loginAndGetRefreshToken();
        // 2. ログアウト → 204
        postToken("/customers/logout", refreshToken).andExpect(status().isNoContent());
        // 3. 更新 → 401
        postToken("/customers/refresh", refreshToken)
                .andExpect(status().isUnauthorized());
        // 4. もう一度ログアウト → 204
        postToken("/customers/logout", refreshToken).andExpect(status().isNoContent());
        // 5. "dummy-token" でログアウト → 204
        postToken("/customers/logout", "dummy-token").andExpect(status().isNoContent());
    }

    @Test
    void 使えないトークンはどれも同じ返事になる() throws Exception {
        // 取り消し済み
        String revoked = loginAndGetRefreshToken();
        postToken("/customers/logout", revoked);

        // 期限切れ
        Long customerId = customerRepository.findByEmail("taro@example.com").orElseThrow().getId();
        refreshTokenRepository.save(
                new RefreshToken(customerId, RandomToken.hash("expired-token"), Instant.now().minusSeconds(1)));

        String body = rejectedBody("dummy-token"); // でたらめ
        assertThat(rejectedBody(revoked)).isEqualTo(body);
        assertThat(rejectedBody("expired-token")).isEqualTo(body);
    }
}
