-- 再起動時に既存のテーブル・予約記録を消さない。
CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    role VARCHAR(20) NOT NULL CHECK (role IN ('CUSTOMER', 'STAFF')),
    UNIQUE (name, role)
);

CREATE TABLE IF NOT EXISTS reservation (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    staff_id BIGINT NOT NULL REFERENCES users(id),
    record_date DATE NOT NULL,
    time_slot TIME NOT NULL,
    menu VARCHAR(100) NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('予約済', 'キャンセル済'))
);

-- 予約済の行だけを対象にしたPostgreSQLの一意インデックス。
-- キャンセルした枠は再予約でき、同時登録でも二重予約をDBで阻止できる。
CREATE UNIQUE INDEX IF NOT EXISTS uq_reservation_staff_slot
    ON reservation (staff_id, record_date, time_slot) WHERE status = '予約済';
CREATE UNIQUE INDEX IF NOT EXISTS uq_reservation_customer_slot
    ON reservation (user_id, record_date, time_slot) WHERE status = '予約済';
