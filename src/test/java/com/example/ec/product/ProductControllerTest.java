package com.example.ec.product;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.ec.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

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

    @Test
    void 商品を登録できる() throws Exception {
        // ① 登録する
        mockMvc.perform(post("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "みかん", "price": 200}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.name").value("みかん"))
                .andExpect(jsonPath("$.description").isEmpty())
                .andExpect(jsonPath("$.price").value(200));

        // ② 振られた番号をDBに聞く
        Long id = jdbcClient.sql("SELECT id FROM products WHERE name = 'みかん'")
                .query(Long.class).single();

        // ③ その番号で、商品詳細APIから取得できる
        mockMvc.perform(get("/products/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("みかん"));
    }

    @Test
    void 商品名が100文字で価格が0円なら登録できる() throws Exception {
        mockMvc.perform(post("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "%s", "price": 0}
                        """.formatted("あ".repeat(100))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("あ".repeat(100)));

        // 登録されていないことを確かめる
        mockMvc.perform(get("/products"))
                .andExpect(jsonPath("$.products.length()").value(1));
    }

    @Test
    void 入力の間違いをまとめて返す() throws Exception {
        mockMvc.perform(post("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "", "price": -1}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.length()").value(2))
                .andExpect(jsonPath("$.errors[?(@.field == 'name')].message").value("商品名は必須です"))
                .andExpect(jsonPath("$.errors[?(@.field == 'price')].message").value("価格は0以上で入力してください"));

        // 登録されていないことを確かめる
        mockMvc.perform(get("/products"))
                .andExpect(jsonPath("$.products.length()").value(0));
    }

    @Test
    void 商品名がスペースだけなら登録できない() throws Exception {
        mockMvc.perform(post("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "   ", "price": 100}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[?(@.field == 'name')].message").value("商品名は必須です"));

        // 登録されていないことを確かめる
        mockMvc.perform(get("/products"))
                .andExpect(jsonPath("$.products.length()").value(0));
    }

    @Test
    void 商品名が101文字なら登録できない() throws Exception {
        mockMvc.perform(post("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "%s", "price": 100}
                        """.formatted("あ".repeat(101))))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[?(@.field == 'name')].message").value("商品名は100文字以内で入力してください"));

        // 登録されていないことを確かめる
        mockMvc.perform(get("/products"))
                .andExpect(jsonPath("$.products.length()").value(0));
    }

    @Test
    void 価格がなければ登録できない() throws Exception {
        mockMvc.perform(post("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "みかん"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[?(@.field == 'price')].message").value("価格は必須です"));

        // 登録されていないことを確かめる
        mockMvc.perform(get("/products"))
                .andExpect(jsonPath("$.products.length()").value(0));
    }
}