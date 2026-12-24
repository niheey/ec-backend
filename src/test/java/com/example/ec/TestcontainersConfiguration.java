package com.example.ec;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    @Bean // Springに「この戻り値を管理して」と頼む
    @ServiceConnection // このコンテナの接続先を、Springに自動で伝える
    PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer("postgres:18"); // 使うイメージ
    }
}