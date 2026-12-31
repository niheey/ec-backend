package com.example.ec.common;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;

class AccessTokenIssuerTest {

    // Springを使わず、自分で組み立てる
    JwtConfig config = new JwtConfig();
    SecretKey key = config.jwtSecretKey("test-only-secret-key-do-not-use-in-production");
    AccessTokenIssuer issuer = new AccessTokenIssuer(config.jwtEncoder(key));

    @Test
    void 証明書には番号と種類が入っている() {
        String token = issuer.issue(3L, Role.CUSTOMER, 15 * 60);

        // 証明書の真ん中の部分を、読める文字に戻す（鍵は使っていない）
        String middle = token.split("\\.")[1];
        String content = new String(Base64.getUrlDecoder().decode(middle), StandardCharsets.UTF_8);

        assertThat(content).contains("\"sub\":\"3\"", "\"role\":\"CUSTOMER\"");

        Map<String, Object> claims = JsonPath.read(content, "$");
        assertThat(claims).containsOnlyKeys("sub", "role", "iat", "exp");

    }
}