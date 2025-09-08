DROP TABLE IF EXISTS reservation CASCADE;
DROP TABLE IF EXISTS shift CASCADE;
DROP TABLE IF EXISTS users CASCADE;

CREATE TABLE users (
    id SERIAL PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    email VARCHAR(255) UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL,
    line_id VARCHAR(255),
    google_token TEXT
);

CREATE TABLE reservation (
    id SERIAL PRIMARY KEY,
    user_id INT NOT NULL,
    staff_id INT,
    record_date DATE NOT NULL,
    time_slot TIME NOT NULL,
    menu VARCHAR(255),
    status VARCHAR(20) DEFAULT '予約済',
    FOREIGN KEY (user_id) REFERENCES users(id),
    FOREIGN KEY (staff_id) REFERENCES users(id)
);

CREATE TABLE shift (
    id SERIAL PRIMARY KEY,
    staff_id INT NOT NULL,
    record_date DATE NOT NULL,
    start_time TIME,
    end_time TIME,
    FOREIGN KEY (staff_id) REFERENCES users(id)
);
