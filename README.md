# ResQDesk – Database Setup and SQL Queries

## 1. Create Database

```sql
CREATE DATABASE IF NOT EXISTS resqdesk_db;

USE resqdesk_db;
```

## 2. Users Table (Register and Sign In)

```sql
CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL
);

-- View users table structure
DESCRIBE users;

-- Display registered users
SELECT * FROM users;
```

## 3. Password Resets Table (Forgot Password and Reset Password)

```sql
CREATE TABLE IF NOT EXISTS password_resets (
    id INT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(100) NOT NULL,
    token VARCHAR(100) NOT NULL,
    expiry DATETIME NOT NULL,
    used BOOLEAN DEFAULT FALSE
);

-- View table structure
DESCRIBE password_resets;

-- Display password reset records
SELECT * FROM password_resets;
```

## 4. Aid Requests Table

```sql
CREATE TABLE IF NOT EXISTS aid_requests (
    request_id INT AUTO_INCREMENT PRIMARY KEY,
    requester_name VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL,
    aid_type VARCHAR(50) NOT NULL,
    priority VARCHAR(20) NOT NULL,
    description TEXT NOT NULL,
    status VARCHAR(30) DEFAULT 'Pending',
    location VARCHAR(100) NOT NULL DEFAULT '',
    request_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- View table structure
DESCRIBE aid_requests;

-- Display all aid requests
SELECT * FROM aid_requests;

-- Display latest aid requests first
SELECT * FROM aid_requests
ORDER BY request_id DESC;
```

## 5. Shelters Table (Shelter Management)

```sql
CREATE TABLE IF NOT EXISTS shelters (
    shelter_id INT AUTO_INCREMENT PRIMARY KEY,
    shelter_name VARCHAR(100) NOT NULL,
    area VARCHAR(50) NOT NULL,
    capacity INT NOT NULL,
    occupancy INT NOT NULL DEFAULT 0,
    status VARCHAR(10) NOT NULL
);

-- View table structure
DESCRIBE shelters;

-- Display all shelters
SELECT * FROM shelters;
```

## 6. Display All Available Tables

```sql
SHOW TABLES;
```

## 7. Database Verification

Use the following queries to verify that the tables have been created successfully.

```sql
DESCRIBE users;
DESCRIBE password_resets;
DESCRIBE aid_requests;
DESCRIBE shelters;

SHOW TABLES;
```
