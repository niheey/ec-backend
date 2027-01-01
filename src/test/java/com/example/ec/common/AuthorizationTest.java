package com.example.ec.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.ec.TestcontainersConfiguration;
import com.example.ec.product.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc // MockMvcを使えるようにする
@Transactional
public class AuthorizationTest {
    @Autowired
    MockMvc mockMvc;
    @Autowired
    JdbcClient jdbcClient;
    @Autowired
    AccessTokenIssuer accessTokenIssuer;

    @Autowired
    ProductRepository productRepository;

    private MockHttpServletRequestBuilder withRole(MockHttpServletRequestBuilder request, String role) {
        if (role.isEmpty()) {
            return request; // 証明書なし
        }
        return request.header("Authorization", "Bearer " + accessTokenIssuer.issue(1L, Role.valueOf(role), 15 * 60));
    }

    @ParameterizedTest
    @CsvSource({
            "'', 401", // 証明書なし
            "CUSTOMER, 403", // 会員
    })
    void 管理者でなければ商品を登録できない(String role, int expectedStatus) throws Exception {
        mockMvc.perform(withRole(post("/products"), role)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "みかん", "price": 200}
                        """))
                .andExpect(status().is(expectedStatus))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));

        // products の件数が0だと確かめる
        assertThat(productRepository.count()).isEqualTo(0);
    }

    @ParameterizedTest
    @CsvSource({
            "'', 401", // 証明書なし
            "CUSTOMER, 403", // 会員
    })
    void 管理者でなければ商品を編集できない(String role, int expectedStatus) throws Exception {
        // あらかじめDBに商品を登録しておく
        Long id = jdbcClient.sql("INSERT INTO products (name, price) VALUES ('りんご', 100) RETURNING id")
                .query(Long.class).single();

        mockMvc.perform(withRole(put("/products/{id}", id), role)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "りんご", "price": 1}
                        """))
                .andExpect(status().is(expectedStatus))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));

        // 価格が変更されていない事を確かめる
        mockMvc.perform(get("/products/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(100));
    }

    @Test
    void 管理者は会員の情報を見られない() throws Exception {

        mockMvc.perform(withRole(get("/customers/me"), "ADMIN")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("この操作をする権限がありません"));
    }

    @ParameterizedTest
    @CsvSource({
            "'', 401", // 証明書なし
            "ADMIN, 403", // 管理者
    })
    void 会員でなければ名前を変更できない(String role, int expectedStatus) throws Exception {
        mockMvc.perform(withRole(put("/customers/me"), role)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "山田太郎"}
                        """))
                .andExpect(status().is(expectedStatus))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));

    }

}
