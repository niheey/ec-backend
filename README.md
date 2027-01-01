# ec-backend

[![CI](https://github.com/niheey/ec-backend/actions/workflows/ci.yml/badge.svg)](https://github.com/niheey/ec-backend/actions/workflows/ci.yml)

ダミーECサイトのAPI開発を通してspring bootを勉強するリポジトリ

**API 10 / テーブル 4 / テスト 94**(2027-01-01時点)

## 解決した問題

- **商品一覧が遅い**: 10万件で約0.48秒 → 約0.01秒。ページングとインデックスで改善 ([#14](https://github.com/niheey/ec-backend/pull/14))
- **同時に会員登録すると500エラーになる**: 再現してから、DBの制約を使って409を返すように修正 ([#18](https://github.com/niheey/ec-backend/pull/18))
- **管理者の証明書で、同じ番号の会員の情報が見える**: 再現してから、権限のチェックを追加 ([#24](https://github.com/niheey/ec-backend/pull/24))
- **ログインを取り消せない**: 証明書を盗まれると1時間使われ続けた。15分の証明書と、取り消せるリフレッシュトークンに分けて対応

## 技術構成

Java 25 / Spring Boot 4.2 / PostgreSQL 18 / Flyway / Spring Data JPA / Spring Security(JWT) / Testcontainers / GitHub Actions

## 進め方

issue → 実装 → PR → レビューの順で進めています。issueの作成とレビューはAI(Claude)、実装とマイグレーション、設計の判断は自分で行っています。

## この先

在庫と注文、同時注文への対策、会員に名前を足す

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

2. 1人目の管理者アカウントを用意する

   ```
   echo "ADMIN_EMAIL=admin@example.com" >> .env
   echo "ADMIN_PASSWORD=$(openssl rand -base64 18)" >> .env
   ```

   ※なくても起動はするが、管理者は作られない

   ※一度作られたら、.env を変えてもパスワードは変わらない

3. DBを起動する

   ```bash
   docker compose up -d
   ```

4. アプリを起動する

   ```bash
   ./gradlew bootRun
   ```

起動時に、Flywayがテーブルを自動で作成します。

## テスト

```bash
./gradlew test
```

テスト用のDBは自動で用意されるので、鍵の用意とDBの起動は不要です。Dockerは起動しておいてください。
