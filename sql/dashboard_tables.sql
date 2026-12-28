-- Tables the ResQDesk dashboard reads.
-- Safe to run: IF NOT EXISTS keeps every table and row that is already there.
-- The columns are the ones used in each member's DAO class.
CREATE DATABASE IF NOT EXISTS resqdesk_db CHARACTER SET utf8mb4;
USE resqdesk_db;

-- Incident page
CREATE TABLE IF NOT EXISTS incidents (
    id INT AUTO_INCREMENT PRIMARY KEY,
    incident_type VARCHAR(80) NOT NULL,
    incident_date DATE NOT NULL,
    ward VARCHAR(50) NOT NULL,
    affected_families INT NOT NULL DEFAULT 0,
    affected_people INT NOT NULL DEFAULT 0,
    severity VARCHAR(20) NOT NULL
);

-- Aid Request page (area and request_date are used by the Report page)
CREATE TABLE IF NOT EXISTS aid_requests (
    request_id INT AUTO_INCREMENT PRIMARY KEY,
    requester_name VARCHAR(150) NOT NULL,
    email VARCHAR(150),
    location VARCHAR(150),
    area VARCHAR(100),
    aid_type VARCHAR(80) NOT NULL,
    priority VARCHAR(20) NOT NULL DEFAULT 'Normal',
    description VARCHAR(500),
    status VARCHAR(20) NOT NULL DEFAULT 'Pending',
    request_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Shelter page
CREATE TABLE IF NOT EXISTS shelters (
    shelter_id INT AUTO_INCREMENT PRIMARY KEY,
    shelter_name VARCHAR(150) NOT NULL,
    area VARCHAR(100),
    capacity INT NOT NULL,
    occupancy INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'Active'
);

-- Volunteer page
CREATE TABLE IF NOT EXISTS volunteers (
    volunteer_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL UNIQUE,
    phone VARCHAR(25),
    location VARCHAR(150)
);

-- Notifications page
CREATE TABLE IF NOT EXISTS notifications (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    type VARCHAR(40) NOT NULL,
    title VARCHAR(150) NOT NULL,
    message VARCHAR(500),
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Items Distributed reads donation_allocations. Its script is
-- sql/donations.sql in the Donation_nawaraj branch.
SHOW TABLES;
