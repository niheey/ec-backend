package com.example.ec.common;

import java.time.Instant;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

@Component
public class AccessTokenIssuer {

    private final JwtEncoder jwtEncoder;

    public AccessTokenIssuer(JwtEncoder jwtEncoder) {
        this.jwtEncoder = jwtEncoder;
    }

    public String issue(Long id, Role role, long expiresInSeconds) {
        Instant now = Instant.now();

        // 証明書に書く内容
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(id.toString())
                .claim("role", role.name())
                .issuedAt(now)
                .expiresAt(now.plusSeconds(expiresInSeconds))
                .build();

        // はんこを押して、文字列にする（定型文）
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}