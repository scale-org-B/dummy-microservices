-- Create Databases
CREATE DATABASE IF NOT EXISTS customer_db;
CREATE DATABASE IF NOT EXISTS product_db;
CREATE DATABASE IF NOT EXISTS inventory_db;
CREATE DATABASE IF NOT EXISTS order_db;
CREATE DATABASE IF NOT EXISTS payment_db;
CREATE DATABASE IF NOT EXISTS auth_db;

-- 1. Customer Database Setup & Seed
USE customer_db;
CREATE TABLE IF NOT EXISTS customers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    phone VARCHAR(50)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO customers (name, email, phone) VALUES 
('Alice Smith', 'alice@example.com', '123-456-7890'),
('Bob Jones', 'bob@example.com', '987-654-3210'),
('Charlie Brown', 'charlie@example.com', '555-555-5555')
ON DUPLICATE KEY UPDATE name=name;

-- 2. Product Database Setup & Seed
USE product_db;
CREATE TABLE IF NOT EXISTS products (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    price DECIMAL(10,2) NOT NULL,
    description VARCHAR(500)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO products (name, price, description) VALUES
('Developer Laptop Pro', 1299.99, 'Ultra fast developer laptop with 32GB RAM'),
('Wireless Ergonomic Keyboard', 89.99, 'Split ergonomic keyboard with mechanical switches'),
('4K UltraWide Monitor 34"', 449.99, '34 inch curved ultrawide IPS monitor'),
('USB-C Multiport Adapter', 39.99, '8-in-1 USB-C hub with HDMI and Ethernet'),
('Noise Cancelling Headphones', 199.99, 'Over-ear headphones with active noise cancellation')
ON DUPLICATE KEY UPDATE name=name;

-- 3. Inventory Database Setup & Seed
USE inventory_db;
CREATE TABLE IF NOT EXISTS inventory (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT UNIQUE NOT NULL,
    quantity INT NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO inventory (product_id, quantity) VALUES
(1, 15),
(2, 50),
(3, 25),
(4, 100),
(5, 40)
ON DUPLICATE KEY UPDATE product_id=product_id;

-- 4. Order Database Setup & Seed
USE order_db;
CREATE TABLE IF NOT EXISTS orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    total_price DECIMAL(10,2) NOT NULL,
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO orders (customer_id, product_id, quantity, total_price, status) VALUES
(1, 2, 1, 89.99, 'COMPLETED')
ON DUPLICATE KEY UPDATE id=id;

-- 5. Payment Database Setup & Seed
USE payment_db;
CREATE TABLE IF NOT EXISTS payments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    amount DECIMAL(10,2) NOT NULL,
    status VARCHAR(50) NOT NULL,
    transaction_id VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO payments (order_id, amount, status, transaction_id) VALUES
(1, 89.99, 'SUCCESS', 'TXN-ABC-123456')
ON DUPLICATE KEY UPDATE id=id;

-- 6. Auth Database Setup
USE auth_db;
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(255) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    name VARCHAR(255) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO auth_db.users (email, password, name) VALUES
('user123@example.com', 'password', 'DemoUser');