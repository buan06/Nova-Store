CREATE DATABASE IF NOT EXISTS novastore
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE novastore;

CREATE TABLE IF NOT EXISTS users (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(24) NOT NULL UNIQUE,
  display_name VARCHAR(120) NOT NULL,
  email VARCHAR(190) NULL UNIQUE,
  phone VARCHAR(20) NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  role ENUM('ADMIN','CUSTOMER') NOT NULL DEFAULT 'CUSTOMER',
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Tài khoản admin sẽ được Java Server tự tạo ở lần chạy đầu tiên:
-- username: admin
-- password: Admin@123
-- Khách hàng đăng ký qua website sẽ luôn được gán role CUSTOMER.
