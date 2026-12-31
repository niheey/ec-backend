package com.example.ec.common;

import java.util.Locale;

public class EmailNormalizer {

    // メールアドレスの前後の空白を取り、小文字にする
    public static String normalize(String email) {
        if (email == null) {
            return null;
        }
        return email.strip().toLowerCase(Locale.ROOT); // 前後の空白を取り、小文字にする
    }
}
