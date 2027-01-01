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
class CustomersTableTest {

    @Autowired
    JdbcClient jdbcClient; // SQLを実行する道具。Springが用意してくれる

    @Test
    void 正しい会員は登録できる() {
        int count = jdbcClient
                .sql("INSERT INTO customers (email, password_hash, name) VALUES ('a@example.com', 'dummy', '山田太郎')")
                .update(); // 登録できた行数が返る

        assertThat(count).isEqualTo(1);
    }

    @Test
    void 同じメールアドレスの会員は登録できない() {
        // 1回目：成功する
        jdbcClient
                .sql("INSERT INTO customers (email, password_hash, name) VALUES ('a@example.com', 'dummy', '山田太郎')")
                .update();

        // 2回目：失敗する
        assertThatThrownBy(() -> jdbcClient
                .sql("INSERT INTO customers (email, password_hash, name) VALUES ('a@example.com', 'dummy', '山田太郎')")
                .update())
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("duplicate")
                .hasMessageContaining("customers_email_key");
    }

    @Test
    void 大文字を含むメールアドレスは登録できない() {
        assertThatThrownBy(() -> jdbcClient
                .sql("INSERT INTO customers (email, password_hash, name) VALUES ('A@example.com', 'dummy', '山田太郎')")
                .update())
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("customers_email_lowercase_check");
    }

    @Test
    void メールアドレスは254文字まで登録できる() {
        int count = jdbcClient
                .sql("INSERT INTO customers (email, password_hash, name) VALUES (:email, 'dummy', '山田太郎')")
                .param("email", "a".repeat(254)).update();

        assertThat(count).isEqualTo(1);

        assertThatThrownBy(() -> jdbcClient
                .sql("INSERT INTO customers (email, password_hash, name) VALUES (:email, 'dummy', '山田太郎')")
                .param("email", "a".repeat(255))
                .update())
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("customers_email_length_check");
    }

    @Test
    void 名前がなければ登録できない() {
        assertThatThrownBy(() -> jdbcClient
                .sql("INSERT INTO customers (email, password_hash) VALUES ('A@example.com', 'dummy')")
                .update())
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("null value in column \"name\"");
    }

    @Test
    void 名前は100文字まで登録できる() {
        int count = jdbcClient
                .sql("INSERT INTO customers (email, password_hash, name) VALUES ('a@example.com', 'dummy', :name)")
                .param("name", "a".repeat(100)).update();

        assertThat(count).isEqualTo(1);

        assertThatThrownBy(() -> jdbcClient
                .sql("INSERT INTO customers (email, password_hash, name) VALUES ('b@example.com', 'dummy', :name)")
                .param("name", "a".repeat(101))
                .update())
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("customers_name_length_check");
    }

    @Test
    void 空白だけの名前は断る() {
        assertThatThrownBy(() -> jdbcClient
                .sql("INSERT INTO customers (email, password_hash, name) VALUES ('a@example.com', 'dummy', ' \u3000')")
                .update())
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("customers_name_not_blank_check");
    }

}