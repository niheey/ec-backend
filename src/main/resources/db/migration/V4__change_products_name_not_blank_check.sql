ALTER TABLE products
    DROP CONSTRAINT products_name_not_blank_check;

ALTER TABLE products
    ADD CONSTRAINT products_name_not_blank_check
    -- chr(12288) は全角スペース
    CHECK (btrim(name, ' ' || chr(12288)) <> '');