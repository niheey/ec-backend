package com.example.ec.customer;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity // このクラスはテーブルに対応する、という印
@Table(name = "customers") // 対応するテーブルの名前
public class Customer {

    @Id // この項目が主キー、という印
    @GeneratedValue(strategy = GenerationType.IDENTITY) // 番号はDBが振る
    private Long id;

    private String email;
    private String passwordHash;

    @CreationTimestamp
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    public Customer(String email, String passwordHash) {
        this.email = email;
        this.passwordHash = passwordHash;
    }

    protected Customer() { // JPAがオブジェクトを作るときに使う。消さない
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }
}
