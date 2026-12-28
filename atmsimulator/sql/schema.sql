-- 1. Create and select the database
CREATE DATABASE IF NOT EXISTS atm_simulator;
USE atm_simulator;

-- 2. Table for user authentication and current balance
CREATE TABLE IF NOT EXISTS accounts (
    account_number VARCHAR(20) PRIMARY KEY,
    pin VARCHAR(10) NOT NULL,
    holder_name VARCHAR(100) NOT NULL,
    account_type VARCHAR(30) DEFAULT 'Savings',
    balance DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 3. Table for transaction history (Mini Statement)
CREATE TABLE IF NOT EXISTS transactions (
    transaction_id INT AUTO_INCREMENT PRIMARY KEY,
    account_number VARCHAR(20) NOT NULL,
    transaction_type ENUM('Deposit', 'Withdrawal', 'Fast Cash', 'PIN Change') NOT NULL,
    amount DECIMAL(12, 2) NOT NULL,
    transaction_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (account_number) REFERENCES accounts(account_number) ON DELETE CASCADE
);

-- 4. Insert a sample test account so you can log in immediately
INSERT INTO accounts (account_number, pin, holder_name, account_type, balance)
VALUES ('1234567890', '1234', 'Abhishek', 'Savings', 10000.00);

INSERT INTO transactions (account_number, transaction_type, amount)
VALUES ('1234567890', 'Deposit', 10000.00);
