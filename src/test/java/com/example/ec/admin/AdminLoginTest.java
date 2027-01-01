package com.example.ec.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.ec.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class AdminLoginTest {
    @Autowired
    MockMvc mockMvc;
    @Autowired
    JwtDecoder jwtDecoder;
    @Autowired
    AdminRepository adminRepository;
    @Autowired
    PasswordEncoder passwordEncoder;

    @BeforeEach
    void 管理者を用意しておく() {
        adminRepository.save(new Admin("admin@example.com", passwordEncoder.encode("admin-password")));
    }

    @Test
    void 正しいパスワードならADMINの証明書を返す() throws Exception {
        String body = mockMvc.perform(post("/admins/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "admin@example.com", "password": "admin-password"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expiresIn").value(3600))
                .andReturn().getResponse().getContentAsString();

        String token = JsonPath.read(body, "$.accessToken");
        assertThat(jwtDecoder.decode(token).getClaimAsString("role")).isEqualTo("ADMIN");
    }

    @ParameterizedTest
    @CsvSource({
            "admin@example.com, invalid_password", // パスワードが違う
            "not_exists@example.com, admin-password", // 登録されていない
    })
    void ログインに失敗したらどちらも同じ返事をする(String email, String password) throws Exception {
        mockMvc.perform(post("/admins/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "password": "%s"}
                        """.formatted(email, password)))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("メールアドレスまたはパスワードが正しくありません"));
    }

    @Test
    void 会員は管理者としてログインできない() throws Exception {
        // 会員を登録する
        mockMvc.perform(post("/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "taro@example.com", "password": "password123", "name": "山田太郎"}
                        """))
                .andExpect(status().isCreated());

        // 会員ログインは成功する
        mockMvc.perform(post("/customers/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": " Taro@Example.com ", "password": "password123"}
                        """))
                .andExpect(status().isOk());

        // 管理者ログインは失敗する
        mockMvc.perform(post("/admins/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": " Taro@Example.com ", "password": "password123"}
                        """))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));

    }
}
