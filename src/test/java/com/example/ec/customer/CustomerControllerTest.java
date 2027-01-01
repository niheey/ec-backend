package com.example.ec.customer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.ec.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc // MockMvcを使えるようにする
@Transactional
public class CustomerControllerTest {
    @Autowired
    MockMvc mockMvc;
    @Autowired
    JdbcClient jdbcClient;
    @Autowired
    PasswordEncoder passwordEncoder;

    @Test
    void 会員を登録できる() throws Exception {
        mockMvc.perform(post("/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "taro@example.com", "password": "password123", "name": "山田太郎"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.email").value("taro@example.com"))
                .andExpect(content().string(not(containsString("password123"))))
                .andExpect(content().string(not(containsString("bcrypt"))))
                .andExpect(jsonPath("$.name").value("山田太郎"));

        // DBには、ハッシュになって入っている
        String savedHash = jdbcClient
                .sql("SELECT password_hash FROM customers WHERE email = 'taro@example.com'")
                .query(String.class).single();
        assertThat(savedHash).isNotEqualTo("password123");
        assertThat(passwordEncoder.matches("password123", savedHash)).isTrue();
    }

    @Test
    void メールアドレスは空白を除いて小文字で登録する() throws Exception {
        mockMvc.perform(post("/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": " Taro@Example.com ", "password": "password123", "name": "山田太郎"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("taro@example.com"));
    }

    @Test
    void 登録済みのメールアドレスなら409を返す() throws Exception {
        mockMvc.perform(post("/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "taro@example.com", "password": "password123", "name": "山田太郎"}
                        """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": " Taro@Example.com ", "password": "password123", "name": "山田太郎"}
                        """))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value("このメールアドレスは登録済みです"));

        Long count = jdbcClient.sql("SELECT count(*) FROM customers")
                .query(Long.class).single();
        assertThat(count).isEqualTo(1);
    }

    @ParameterizedTest
    @CsvSource({
            "taro, メールアドレスの形が正しくありません",
            "'   ', メールアドレスは必須です",
    })
    void 間違ったメールアドレスは断る(String email, String message) throws Exception {
        mockMvc.perform(post("/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "password": "password123", "name": "山田太郎"}
                        """.formatted(email)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[?(@.field == 'email')].message").value(message));
    }

    @ParameterizedTest
    @CsvSource({
            "abc1234, パスワードは8文字以上64文字以内で入力してください",
            "パスワード12345, パスワードは半角の英数字と記号で入力してください",
            "pass word123, パスワードは半角の英数字と記号で入力してください",
    })
    void 間違ったパスワードは断る(String password, String message) throws Exception {
        mockMvc.perform(post("/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "taro@example.com", "password": "%s", "name": "山田太郎"}
                        """.formatted(password)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[?(@.field == 'password')].message").value(message));
    }

    @Test
    void パスワードは8文字から64文字まで使える() throws Exception {
        mockMvc.perform(post("/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "a@example.com", "password": "%s", "name": "山田太郎"}
                        """.formatted("z".repeat(8))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "b@example.com", "password": "%s", "name": "山田太郎"}
                        """.formatted("z".repeat(64))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "c@example.com", "password": "%s", "name": "山田太郎"}
                        """.formatted("z".repeat(65))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 名前の前後の空白を取り除いて登録する() throws Exception {
        mockMvc.perform(post("/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": " Taro@Example.com ", "password": "password123", "name": "　山田 太郎 "}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("山田 太郎"));
    }

    @Test
    void 空白だけの名前は断る() throws Exception {
        mockMvc.perform(post("/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "taro@example.com", "password": "password123", "name": " \u3000"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[?(@.field == 'name')].message").value("名前は必須です"));
    }

    @Test
    void 名前は100文字まで使える() throws Exception {
        mockMvc.perform(post("/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "a@example.com", "password": "password123", "name": "%s"}
                        """.formatted("a".repeat(100))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "b@example.com", "password": "password123", "name": "%s"}
                        """.formatted("a".repeat(101))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[?(@.field == 'name')].message").value("名前は100文字以内で入力してください"));
    }

    @Test
    void 必須の項目がなければまとめて返す() throws Exception {
        mockMvc.perform(post("/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.length()").value(3))
                .andExpect(jsonPath("$.errors[?(@.field == 'email')].message").value("メールアドレスは必須です"))
                .andExpect(jsonPath("$.errors[?(@.field == 'password')].message").value("パスワードは必須です"))
                .andExpect(jsonPath("$.errors[?(@.field == 'name')].message").value("名前は必須です"));
    }
}
