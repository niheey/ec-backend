CREATE TABLE refresh_tokens (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    customer_id bigint NOT NULL
        CONSTRAINT refresh_tokens_customer_id_fkey REFERENCES customers (id),
    token_hash text NOT NULL
        CONSTRAINT refresh_tokens_token_hash_key UNIQUE,
    expires_at    timestamptz NOT NULL,
    revoked_at    timestamptz,  -- 空でもよい（空＝まだ使える）
    created_at    timestamptz NOT NULL DEFAULT now()
);