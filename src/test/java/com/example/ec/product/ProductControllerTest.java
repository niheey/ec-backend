package com.example.ec.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.ec.TestcontainersConfiguration;
import com.example.ec.common.AccessTokenIssuer;
import com.example.ec.common.Role;
import jakarta.persistence.EntityManager;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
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
class ProductControllerTest {

    @Autowired
    MockMvc mockMvc;
    @Autowired
    JdbcClient jdbcClient;
    @Autowired
    EntityManager entityManager;
    @Autowired
    AccessTokenIssuer accessTokenIssuer;

    private MockHttpServletRequestBuilder postAsAdmin(String url, Object... values) {
        String token = accessTokenIssuer.issue(1L, Role.ADMIN, 60 * 60);
        return post(url, values).header("Authorization", "Bearer " + token);
    }

    private MockHttpServletRequestBuilder putAsAdmin(String url, Object... values) {
        String token = accessTokenIssuer.issue(1L, Role.ADMIN, 60 * 60);
        return put(url, values).header("Authorization", "Bearer " + token);
    }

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
        mockMvc.perform(postAsAdmin("/products")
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
        mockMvc.perform(postAsAdmin("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "%s", "price": 0}
                        """.formatted("あ".repeat(100))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("あ".repeat(100)));

        // 登録が1件あることを確かめる
        mockMvc.perform(get("/products"))
                .andExpect(jsonPath("$.products.length()").value(1));
    }

    @Test
    void 入力の間違いをまとめて返す() throws Exception {
        mockMvc.perform(postAsAdmin("/products")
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
        mockMvc.perform(postAsAdmin("/products")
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
    void 商品名が全角スペースだけなら登録できない() throws Exception {
        mockMvc.perform(postAsAdmin("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "\u3000\u3000", "price": 100}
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
        mockMvc.perform(postAsAdmin("/products")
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
        mockMvc.perform(postAsAdmin("/products")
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

    @Test
    void 価格が数字でなければ登録できない() throws Exception {
        mockMvc.perform(postAsAdmin("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "みかん", "price": "abc"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[?(@.field == 'price')].message").value("正しい形式で入力してください"))
                .andExpect(content().string(not(containsString("java."))));

        // 登録されていないことを確かめる
        mockMvc.perform(get("/products"))
                .andExpect(jsonPath("$.products.length()").value(0));
    }

    @Test
    void JSONが壊れていれば断る() throws Exception {
        mockMvc.perform(postAsAdmin("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "みかん",
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.detail").value("入力内容に誤りがあります"))
                .andExpect(content().string(not(containsString("java."))));

        // 登録されていないことを確かめる
        mockMvc.perform(get("/products"))
                .andExpect(jsonPath("$.products.length()").value(0));
    }

    @Test
    void 商品を更新できる() throws Exception {
        Long id = jdbcClient.sql("""
                INSERT INTO products (name, price) VALUES
                ('りんご', 100)
                RETURNING id
                """).query(Long.class).single();

        mockMvc.perform(putAsAdmin("/products/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "青森りんご", "description": "甘い", "price": 150}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("青森りんご"))
                .andExpect(jsonPath("$.description").value("甘い"))
                .andExpect(jsonPath("$.price").value(150));

        entityManager.flush(); // 覚えている変更を、今すぐSQLにして実行する

        // DBに保存されたか、SQLで直接確かめる
        String savedName = jdbcClient.sql("SELECT name FROM products WHERE id = :id")
                .param("id", id)
                .query(String.class).single();
        assertThat(savedName).isEqualTo("青森りんご");
    }

    @Test
    void 更新すると更新日時だけが新しくなる() throws Exception {
        OffsetDateTime oldTime = OffsetDateTime.parse("2026-01-01T00:00:00Z");
        Long id = jdbcClient.sql("""
                INSERT INTO products (name, price, created_at, updated_at) VALUES
                ('りんご', 100, :oldTime, :oldTime)
                RETURNING id
                """).param("oldTime", oldTime).query(Long.class).single();

        mockMvc.perform(putAsAdmin("/products/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "青森りんご", "price": 150}
                        """))
                .andExpect(status().isOk());

        entityManager.flush();

        OffsetDateTime createdAt = jdbcClient.sql("SELECT created_at FROM products WHERE id = :id")
                .param("id", id).query(OffsetDateTime.class).single();
        OffsetDateTime updatedAt = jdbcClient.sql("SELECT updated_at FROM products WHERE id = :id")
                .param("id", id).query(OffsetDateTime.class).single();

        assertThat(createdAt).isEqualTo(oldTime);
        assertThat(updatedAt).isAfter(oldTime);
    }

    @Test
    void 更新しても他の商品は変わらない() throws Exception {
        Long id = jdbcClient.sql("""
                INSERT INTO products (name, price) VALUES
                ('りんご', 100)
                RETURNING id
                """).query(Long.class).single();

        jdbcClient.sql("""
                INSERT INTO products (name, price) VALUES
                ('みかん', 200)
                """).update();

        mockMvc.perform(putAsAdmin("/products/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "青森りんご", "price": 150}
                        """))
                .andExpect(status().isOk());

        entityManager.flush();

        Long count = jdbcClient.sql("SELECT count(*) FROM products WHERE name = 'みかん' AND price = 200")
                .query(Long.class).single();
        assertThat(count).isEqualTo(1);
    }

    @Test
    void 説明を送らなければ説明は空になる() throws Exception {
        Long id = jdbcClient.sql("""
                INSERT INTO products (name, description, price) VALUES
                ('りんご', '赤い', 100)
                RETURNING id
                """).query(Long.class).single();

        mockMvc.perform(putAsAdmin("/products/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "青森りんご", "price": 150}
                        """))
                .andExpect(status().isOk());

        entityManager.flush();

        Long count = jdbcClient.sql("SELECT count(*) FROM products WHERE id = :id AND description IS NULL")
                .param("id", id).query(Long.class).single();
        assertThat(count).isEqualTo(1);
    }

    @Test
    void 存在しない商品を更新すると404を返す() throws Exception {
        mockMvc.perform(putAsAdmin("/products/0")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "青森りんご", "price": 150}
                        """))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("商品が見つかりません: id=0"));
    }

    @Test
    void 間違った値では更新できない() throws Exception {
        Long id = jdbcClient.sql("""
                INSERT INTO products (name, description, price) VALUES
                ('りんご', '赤い', 100)
                RETURNING id
                """).query(Long.class).single();

        mockMvc.perform(putAsAdmin("/products/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "", "price": -1}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(2));

        entityManager.flush();

        Long count = jdbcClient.sql("SELECT count(*) FROM products WHERE id = :id AND name = 'りんご' AND price = 100")
                .param("id", id).query(Long.class).single();
        assertThat(count).isEqualTo(1);
    }

    @Test
    void 商品名がスペースだけなら更新できない() throws Exception {
        Long id = jdbcClient.sql("""
                INSERT INTO products (name, description, price) VALUES
                ('りんご', '赤い', 100)
                RETURNING id
                """).query(Long.class).single();

        mockMvc.perform(putAsAdmin("/products/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": " \u3000 ", "price": 100}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[?(@.field == 'name')].message").value("商品名は必須です"));

        entityManager.flush();

        Long count = jdbcClient.sql("SELECT count(*) FROM products WHERE id = :id AND name = 'りんご' AND price = 100")
                .param("id", id).query(Long.class).single();
        assertThat(count).isEqualTo(1);
    }

    @Test
    void ページに分けても商品が重ならず抜けない() throws Exception {
        // 商品1〜商品5を、同じ日時で登録する
        jdbcClient.sql("""
                INSERT INTO products (name, price)
                SELECT '商品' || n, 100 FROM generate_series(1, 5) AS n
                """).update();

        mockMvc.perform(get("/products").param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.products.length()").value(2))
                .andExpect(jsonPath("$.products[0].name").value("商品5"))
                .andExpect(jsonPath("$.products[1].name").value("商品4"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalCount").value(5));

        mockMvc.perform(get("/products").param("page", "1").param("size", "2"))
                .andExpect(jsonPath("$.products.length()").value(2))
                .andExpect(jsonPath("$.products[0].name").value("商品3"))
                .andExpect(jsonPath("$.products[1].name").value("商品2"));

        mockMvc.perform(get("/products").param("page", "2").param("size", "2"))
                .andExpect(jsonPath("$.products.length()").value(1))
                .andExpect(jsonPath("$.products[0].name").value("商品1"));
    }

    @Test
    void ページの指定を省略すると最初の20件を返す() throws Exception {
        // 商品1〜商品21を、同じ日時で登録する
        jdbcClient.sql("""
                INSERT INTO products (name, price)
                SELECT '商品' || n, 100 FROM generate_series(1, 21) AS n
                """).update();

        mockMvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.products.length()").value(20))
                .andExpect(jsonPath("$.products[0].name").value("商品21"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalCount").value(21));
    }

    @Test
    void 最後より後ろのページなら空の一覧を返す() throws Exception {
        // 商品1〜商品5を、同じ日時で登録する
        jdbcClient.sql("""
                INSERT INTO products (name, price)
                SELECT '商品' || n, 100 FROM generate_series(1, 5) AS n
                """).update();

        mockMvc.perform(get("/products").param("page", "10").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.products.length()").value(0))
                .andExpect(jsonPath("$.totalCount").value(5));
    }

    @Test
    void 間違ったページ指定をまとめて断る() throws Exception {
        mockMvc.perform(get("/products").param("page", "-1").param("size", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.length()").value(2))
                .andExpect(jsonPath("$.errors[?(@.field == 'page')].message").value("ページは0以上で指定してください"))
                .andExpect(jsonPath("$.errors[?(@.field == 'size')].message").value("件数は1以上で指定してください"));
    }

    @Test
    void ページの件数は100件までにする() throws Exception {
        mockMvc.perform(get("/products").param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100));

        mockMvc.perform(get("/products").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[?(@.field == 'size')].message").value("件数は100以下で指定してください"));
    }

    @Test
    void ページが数字でなければJavaの情報を見せずに断る() throws Exception {
        mockMvc.perform(get("/products").param("page", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[?(@.field == 'page')].message").value("正しい形式で入力してください"))
                .andExpect(content().string(not(containsString("java."))));
    }

    @Test
    void 大きすぎるページは断る() throws Exception {
        mockMvc.perform(get("/products").param("page", "1000000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.products.length()").value(0));

        mockMvc.perform(get("/products").param("page", "1000001"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[?(@.field == 'page')].message").value("ページは1000000以下で指定してください"));
    }
}