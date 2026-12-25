-- 架空の顧客・スタッフ。再起動しても重複登録しない。
INSERT INTO users (name, role) VALUES
    ('顧客A', 'CUSTOMER'),
    ('顧客B', 'CUSTOMER'),
    ('スタッフA', 'STAFF'),
    ('スタッフB', 'STAFF')
ON CONFLICT (name, role) DO NOTHING;
