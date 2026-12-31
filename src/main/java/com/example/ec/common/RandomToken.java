package com.example.ec.common;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

public class RandomToken {

    private static final SecureRandom RANDOM = new SecureRandom();

    // 推測できない文字列を作る
    public static String generate() {
        byte[] bytes = new byte[32]; // ① 空の入れ物を用意する
        RANDOM.nextBytes(bytes); // ② ランダムな値で埋める
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes); // ③ 文字にする
    }

    // DBに保存する形にする。同じトークンなら、いつも同じ結果になる
    public static String hash(String token) {
        try {
            MessageDigest sha256 = MessageDigest.getInstance("SHA-256"); // ① 計算する道具
            byte[] result = sha256.digest(token.getBytes(StandardCharsets.UTF_8)); // ② 計算する
            return HexFormat.of().formatHex(result); // ③ 文字にする
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}