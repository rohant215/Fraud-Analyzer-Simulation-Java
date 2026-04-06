-- Financial Fraud Pattern Analyzer - Database Schema
-- Run this file in MySQL before starting the application

CREATE DATABASE IF NOT EXISTS fraud_analyzer;
USE fraud_analyzer;

CREATE TABLE IF NOT EXISTS users (
    user_id VARCHAR(20) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    phone VARCHAR(15),
    address VARCHAR(200),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS admins (
    admin_id VARCHAR(20) PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(20) DEFAULT 'ADMIN'
);

CREATE TABLE IF NOT EXISTS transactions (
    txn_id VARCHAR(20) PRIMARY KEY,
    user_id VARCHAR(20),
    amount DOUBLE NOT NULL,
    txn_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    location VARCHAR(100),
    device_id VARCHAR(50),
    status VARCHAR(20) DEFAULT 'PENDING',
    FOREIGN KEY (user_id) REFERENCES users(user_id)
);

CREATE TABLE IF NOT EXISTS fraud_alerts (
    alert_id VARCHAR(20) PRIMARY KEY,
    txn_id VARCHAR(20),
    risk_score DOUBLE,
    alert_type VARCHAR(50),
    status VARCHAR(20) DEFAULT 'OPEN',
    generated_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (txn_id) REFERENCES transactions(txn_id)
);

CREATE TABLE IF NOT EXISTS transaction_logs (
    log_id VARCHAR(20) PRIMARY KEY,
    txn_id VARCHAR(20),
    log_message TEXT,
    log_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (txn_id) REFERENCES transactions(txn_id)
);

CREATE TABLE IF NOT EXISTS model_weights (
    model_id VARCHAR(20) PRIMARY KEY,
    w1 DOUBLE, w2 DOUBLE, w3 DOUBLE, w4 DOUBLE,
    bias DOUBLE,
    last_trained DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS ml_features (
    feature_id VARCHAR(20) PRIMARY KEY,
    txn_id VARCHAR(20),
    amount DOUBLE,
    txn_count_last_hour INT,
    location_change_flag INT,
    avg_amount_deviation DOUBLE,
    FOREIGN KEY (txn_id) REFERENCES transactions(txn_id)
);

-- Default admin account (password: admin123)
INSERT IGNORE INTO admins VALUES ('A001', 'admin', 'admin123', 'ADMIN');

-- Sample users
-- CORRECT (explicit column names)
INSERT IGNORE INTO users (user_id, name, email, phone, address) VALUES 
('U001', 'Rahul Sharma', 'rahul@example.com', '9876543210', 'Mumbai'),
('U002', 'Priya Patel', 'priya@example.com', '9765432109', 'Delhi'),
('U003', 'Arjun Singh', 'arjun@example.com', '9654321098', 'Bangalore');
