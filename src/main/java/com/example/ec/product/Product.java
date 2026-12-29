package com.example.ec.product;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity // このクラスはテーブルに対応する、という印
@Table(name = "products") // 対応するテーブルの名前
public class Product {

    @Id // この項目が主キー、という印
    @GeneratedValue(strategy = GenerationType.IDENTITY) // 番号はDBが振る
    private Long id;

    private String name;
    private String description;
    private Long price;

    @CreationTimestamp
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    public Product(String name, String description, Long price) {
        this.name = name;
        this.description = description;
        this.price = price;
    }

    protected Product() { // JPAがオブジェクトを作るときに使う。消さない
    }

    public void update(String name, String description, Long price) {
        this.name = name;
        this.description = description;
        this.price = price;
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