package com.example.ec.customer.auth;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasLength;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.ec.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc // MockMvcを使えるようにする
@Transactional
public class CustomerLoginTest {
    @Autowired
    MockMvc mockMvc;
    @Autowired
    JwtEncoder jwtEncoder;

    @BeforeEach
    void 会員を登録しておく() throws Exception {
        mockMvc.perform(post("/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "taro@example.com", "password": "password123", "name": "山田太郎"}
                        """))
                .andExpect(status().isCreated());
    }

    @Test
    void 証明書がなければ401を返す() throws Exception {
        mockMvc.perform(get("/customers/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("ログインが必要です"));
    }

    @Test
    void 正しいパスワードなら証明書を返す() throws Exception {
        mockMvc.perform(post("/customers/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": " Taro@Example.com ", "password": "password123"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").exists())
                .andExpect(jsonPath("$.expiresIn").value(15 * 60))
                .andExpect(jsonPath("$.refreshToken").value(hasLength(43)));
    }

    @ParameterizedTest
    @CsvSource({
            "taro@example.com, invalid_password", // パスワードが違う
            "not_exists@example.com, password123", // 登録されていない
    })
    void ログインに失敗したらどちらも同じ返事をする(String email, String password) throws Exception {
        mockMvc.perform(post("/customers/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "password": "%s"}
                        """.formatted(email, password)))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("メールアドレスまたはパスワードが正しくありません"));
    }

    // テスト用関数
    private String login() throws Exception {
        String body = mockMvc.perform(post("/customers/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "taro@example.com", "password": "password123"}
                        """))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        return JsonPath.read(body, "$.accessToken");
    }

    @Test
    void 証明書があれば自分の情報を返す() throws Exception {
        String token = login();

        mockMvc.perform(get("/customers/me")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.email").value("taro@example.com"));
    }

    @Test
    void 書き換えた証明書なら401を返す() throws Exception {
        String token = login();

        mockMvc.perform(get("/customers/me")
                .header("Authorization", "Bearer " + token + "x"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("ログインが必要です"))
                .andExpect(header().string("WWW-Authenticate", containsString("Invalid signature")));
    }

    @Test
    void 期限切れの証明書なら401を返す() throws Exception {
        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("1")
                .claim("role", "CUSTOMER")
                .issuedAt(now.minusSeconds(7200)) // 2時間前
                .expiresAt(now.minusSeconds(3600)) // 1時間前
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

        // WWW-Authenticate に入っている言葉は "expired"
        mockMvc.perform(get("/customers/me")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("ログインが必要です"))
                .andExpect(header().string("WWW-Authenticate", containsString("expired")));
    }
}