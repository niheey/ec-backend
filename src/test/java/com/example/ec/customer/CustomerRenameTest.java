package com.example.ec.customer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.ec.TestcontainersConfiguration;
import com.example.ec.common.AccessTokenIssuer;
import com.example.ec.common.Role;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc // MockMvcを使えるようにする
// @Transactional はつけない。Customer の rename から消した際に気付けなくなるので
class CustomerRenameTest {
    @Autowired
    MockMvc mockMvc;
    @Autowired
    CustomerRepository customerRepository;
    @Autowired
    AccessTokenIssuer accessTokenIssuer;

    Customer taro;
    Customer hanako;

    @BeforeEach
    void 会員を2人登録しておく() {
        taro = customerRepository.save(new Customer("taro@example.com", "dummy", "未設定"));

        hanako = customerRepository.save(new Customer("hanako@example.com", "dummy", "未設定"));
    }

    @AfterEach
    void 後片付けをする() {
        // @Transactional をつけていないので自動では消えない。自分で消す。
        customerRepository.deleteAll();
    }

    private ResultActions rename(Customer customer, String name) throws Exception {
        String token = accessTokenIssuer.issue(customer.getId(), Role.CUSTOMER, 60);
        return mockMvc.perform(put("/customers/me").contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + token).content("""
                        {"name": "%s"}
                        """.formatted(name)));
    }

    // customerRepository.findById(...) で、DBから読み直す
    private String savedName(Long id) {
        return customerRepository.findById(id).orElseThrow().getName();
    }

    @Test
    void 自分の名前だけを変えられる() throws Exception {
        rename(taro, " 佐藤 太郎 ")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("佐藤 太郎"));

        assertThat(savedName(taro.getId())).isEqualTo("佐藤 太郎");
        assertThat(savedName(hanako.getId())).isEqualTo("未設定");
    }

    @Test
    void 空白だけの名前には変えられない() throws Exception {
        rename(taro, " \u3000")
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[?(@.field == 'name')].message").value("名前は必須です"));

        assertThat(savedName(taro.getId())).isEqualTo("未設定");
    }
}