# ec-backend

ダミーECサイトのAPI開発を通してspring bootを勉強するリポジトリ

## 必要なもの

- JDK 26
- Docker

## 起動方法

1. DBを起動する

   ```bash
   docker compose up -d
   ```

2. アプリを起動する

   ```bash
   ./gradlew bootRun
   ```

起動時に、Flywayがテーブルを自動で作成します。

## テスト

```bash
./gradlew test
```

テスト用のDBは自動で用意されるので、手順1は不要です。Dockerは起動しておいてください。
