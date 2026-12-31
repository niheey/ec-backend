package com.example.ec.common;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RandomTokenTest {

    @Test
    void 毎回違う文字列を作る() {
        String first = RandomToken.generate();
        String second = RandomToken.generate();

        assertThat(first).hasSize(43); // 32バイトを文字にすると43文字になる
        assertThat(first).isNotEqualTo(second);
    }

    @Test
    void 同じトークンならいつも同じハッシュになる() {
        String hash = RandomToken.hash("abc");

        assertThat(hash).isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
        assertThat(RandomToken.hash("abc")).isEqualTo(hash); // もう一度計算しても同じ
    }
}