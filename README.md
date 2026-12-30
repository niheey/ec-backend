# ec-backend

ダミーECサイトのAPI開発を通してspring bootを勉強するリポジトリ

## 必要なもの

- JDK 26
- Docker

## 起動方法

1. `JWT_SECRET` を用意する

   鍵がないとアプリは起動しない。証明書に使う鍵を、.env ファイルに用意する。

   ```
   echo "JWT_SECRET=$(openssl rand -base64 48)" > .env
   ```

   ※注意：.env はコミットしない。

2. DBを起動する

   ```bash
   docker compose up -d
   ```

3. アプリを起動する

   ```bash
   ./gradlew bootRun
   ```

起動時に、Flywayがテーブルを自動で作成します。

## テスト

```bash
./gradlew test
```

テスト用のDBは自動で用意されるので、鍵の用意とDBの起動は不要です。Dockerは起動しておいてください。
