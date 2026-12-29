package com.example.ec;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional // テストが終わるたびに、登録したデータを取り消す
class ProductsTableTest {

    @Autowired
    JdbcClient jdbcClient; // SQLを実行する道具。Springが用意してくれる

    @Test
    void 正しい商品は登録できる() {
        int count = jdbcClient
                .sql("INSERT INTO products (name, price) VALUES ('りんご', 100)")
                .update(); // 登録できた行数が返る

        assertThat(count).isEqualTo(1);
    }

    @Test
    void 商品名がない商品は登録できない() {
        assertThatThrownBy(() -> jdbcClient
                .sql("INSERT INTO products (name, price) VALUES (null, 100)")
                .update())
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("null value in column \"name\"");
    }

    @Test
    void 商品名が空文字なら登録できない() {
        assertThatThrownBy(() -> jdbcClient
                .sql("INSERT INTO products (name, price) VALUES ('', 100)")
                .update())
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("products_name_not_blank_check");
    }

    @Test
    void 商品名がスペースだけなら登録できない() {
        assertThatThrownBy(() -> jdbcClient
                .sql("INSERT INTO products (name, price) VALUES ('   ', 100)")
                .update())
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("products_name_not_blank_check");
    }

    @Test
    void 価格がマイナスの商品は登録できない() {
        assertThatThrownBy(() -> jdbcClient
                .sql("INSERT INTO products (name, price) VALUES ('りんご', -100)")
                .update())
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("products_price_check");
    }

    @Test
    void 価格が0の商品は登録できる() {
        int count = jdbcClient
                .sql("INSERT INTO products (name, price) VALUES ('りんご', 0)")
                .update(); // 登録できた行数が返る

        assertThat(count).isEqualTo(1);
    }

    @Test
    void 商品名が100文字なら登録できる() {
        int count = jdbcClient
                .sql("INSERT INTO products (name, price) VALUES (:name, 0)")
                .param("name", "あ".repeat(100))
                .update(); // 登録できた行数が返る

        assertThat(count).isEqualTo(1);
    }

    @Test
    void 商品名が101文字なら登録できない() {
        assertThatThrownBy(() -> jdbcClient
                .sql("INSERT INTO products (name, price) VALUES (:name, 0)")
                .param("name", "あ".repeat(101))
                .update())
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("products_name_check");
    }

    @Test
    void 商品名が全角スペースだけなら登録できない() {
        assertThatThrownBy(() -> jdbcClient
                .sql("INSERT INTO products (name, price) VALUES (:name, 0)")
                .param("name", "\u3000\u3000")
                .update())
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("products_name_not_blank_check");
    }
}