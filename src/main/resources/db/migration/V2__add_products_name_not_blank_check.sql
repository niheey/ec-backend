ALTER TABLE products
    ADD CONSTRAINT products_name_not_blank_check
    CHECK (btrim(name) <> '');