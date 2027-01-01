-- ① 空でもよい列として足す
ALTER TABLE customers ADD COLUMN name text;

-- ② 今いる会員を埋める
UPDATE customers SET name = '未設定' WHERE name IS NULL;

-- ③ 必須にして、決まりを付ける
ALTER TABLE customers
    ALTER COLUMN name SET NOT NULL,
    ADD CONSTRAINT customers_name_length_check CHECK (char_length(name) <= 100),
    ADD CONSTRAINT customers_name_not_blank_check CHECK (btrim(name, ' ' || chr(12288)) <> '');