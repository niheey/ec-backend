package com.example.ec.customer.auth;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.CreationTimestamp;

@Entity // このクラスはテーブルに対応する、という印
@Table(name = "refresh_tokens") // 対応するテーブルの名前
public class RefreshToken {

    @Id // この項目が主キー、という印
    @GeneratedValue(strategy = GenerationType.IDENTITY) // 番号はDBが振る
    private Long id;

    private Long customerId;
    private String tokenHash;

    private Instant expiresAt;

    private Instant revokedAt;

    @CreationTimestamp
    private Instant createdAt;

    public RefreshToken(Long customerId, String tokenHash, Instant expiresAt) {
        this.customerId = customerId;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
    }

    protected RefreshToken() { // JPAがオブジェクトを作るときに使う。消さない
    }

    public Long getCustomerId() {
        return customerId;
    }

    public boolean isUsable(Instant now) {
        return revokedAt == null && now.isBefore(expiresAt);
    }

    public void revoke(Instant now) {
        if (revokedAt == null) {
            revokedAt = now;
        }
    }
}
