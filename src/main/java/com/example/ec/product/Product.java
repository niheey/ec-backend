package com.example.ec.product;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity // このクラスはテーブルに対応する、という印

@Table(name = "products") // 対応するテーブルの名前
public class Product {

    @Id // この項目が主キー、という印
    @GeneratedValue(strategy = GenerationType.IDENTITY) // 番号はDBが振る
    private Long id;

    private String name;
    private String description;
    private Long price;
    private Instant createdAt;
    private Instant updatedAt;

    protected Product() { // JPAがオブジェクトを作るときに使う。消さない
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public Long getPrice() {
        return price;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}