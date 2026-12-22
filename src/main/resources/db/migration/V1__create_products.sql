CREATE TABLE products (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        text NOT NULL CHECK (char_length(name) <= 100),   -- 必須、100文字以内
    description text,
    price       bigint NOT NULL CHECK (price >= 0),   -- 必須、日本円、0以上
    created_at  timestamptz NOT NULL DEFAULT now(),
    updated_at  timestamptz NOT NULL DEFAULT now()
);