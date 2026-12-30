CREATE TABLE admins (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email         text NOT NULL
        CONSTRAINT admins_email_key UNIQUE
        CONSTRAINT admins_email_length_check CHECK (char_length(email) <= 254)      -- 254文字以内
        CONSTRAINT admins_email_lowercase_check CHECK (lower(email) = email),  -- 小文字だけ
    password_hash text NOT NULL,   -- 必須
    created_at    timestamptz NOT NULL DEFAULT now(),   -- productsと同じ
    updated_at    timestamptz NOT NULL DEFAULT now()    -- productsと同じ
);