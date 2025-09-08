INSERT INTO users (name, email, password, role) VALUES
    ('顧客A', 'customerA@example.com', 'password', 'CUSTOMER'),
    ('スタッフB', 'staffB@example.com', 'STAFF_ROLE', 'STAFF'),
    ('管理者C', 'adminC@example.com', 'adminpass', 'ADMIN');

INSERT INTO shift (staff_id, record_date, start_time, end_time) VALUES
    ((SELECT id FROM users WHERE email = 'staffB@example.com'), CURRENT_DATE, '09:00:00', '17:00:00');