package com.example.ec.product;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

import com.example.ec.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.MediaType;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc // MockMvcを使えるようにする
@Transactional
class ProductControllerTest {

    @Autowired
    MockMvc mockMvc;
    @Autowired
    JdbcClient jdbcClient;

    @Test
    void 商品が0件なら空の一覧を返す() throws Exception {
        mockMvc.perform(get("/products")) // このURLをGETで呼ぶ
                .andExpect(status().isOk()) // ステータスは200のはず
                .andExpect(jsonPath("$.products.length()").value(0)); // 件数は？
    }

    @Test
    void 新しく登録した商品が先に並ぶ() throws Exception {
        jdbcClient.sql("""
                INSERT INTO products (name, price, created_at) VALUES
                ('りんご', 100, '2026-01-02T00:00:00Z'),
                ('みかん', 200, '2026-01-01T00:00:00Z')
                """).update();

        mockMvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.products.length()").value(2))
                .andExpect(jsonPath("$.products[0].name").value("りんご"))
                .andExpect(jsonPath("$.products[1].name").value("みかん"));
    }

    @Test
    void 登録日時が同じなら後から登録した商品が先に並ぶ() throws Exception {
        jdbcClient.sql("""
                INSERT INTO products (name, price, created_at) VALUES
                ('りんご', 100, '2026-01-01T00:00:00Z'),
                ('みかん', 200, '2026-01-01T00:00:00Z')
                """).update();

        mockMvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.products.length()").value(2))
                .andExpect(jsonPath("$.products[0].name").value("みかん"))
                .andExpect(jsonPath("$.products[1].name").value("りんご"));
    }

    @Test
    void 必要な項目だけを返す() throws Exception {
        jdbcClient.sql("""
                INSERT INTO products (name, price) VALUES
                ('りんご', 100)
                """).update(); // 説明なしで、りんご100円を登録する

        mockMvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.products[0].id").exists())
                .andExpect(jsonPath("$.products[0].name").value("りんご"))
                .andExpect(jsonPath("$.products[0].price").value(100))
                .andExpect(jsonPath("$.products[0].description").isEmpty())
                .andExpect(jsonPath("$.products[0].createdAt").doesNotExist()); // 項目がないはず
    }

    @Test
    void 番号で指定した商品を返す() throws Exception {
        Long appleId = jdbcClient.sql("""
                INSERT INTO products (name, price) VALUES
                ('りんご', 100)
                RETURNING id
                """).query(Long.class).single(); // 振られた番号を受け取る

        jdbcClient.sql("""
                INSERT INTO products (name, price) VALUES
                ('みかん', 200)
                """).update();

        mockMvc.perform(get("/products/{id}", appleId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(appleId))
                .andExpect(jsonPath("$.name").value("りんご"))
                .andExpect(jsonPath("$.price").value(100));
    }

    @Test
    void 存在しない商品なら404を返す() throws Exception {
        mockMvc.perform(get("/products/{id}", 0))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("商品が見つかりません: id=0"));
    }

    @Test
    void 番号が数字でなければ400を返す() throws Exception {
        mockMvc.perform(get("/products/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));
    }
}