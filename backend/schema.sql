-- ============================================================
-- MotoNav - Cleaned MySQL Database Schema
-- Database Name: motonav_db
-- ============================================================

CREATE DATABASE IF NOT EXISTS motonav_db;
USE motonav_db;

-- 1. Users Table
CREATE TABLE IF NOT EXISTS users (
    id VARCHAR(50) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    profile_image_url VARCHAR(255) DEFAULT NULL,
    bio TEXT DEFAULT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 2. Bikes (Motorcycle Garage) Table
CREATE TABLE IF NOT EXISTS bikes (
    id VARCHAR(50) PRIMARY KEY,
    user_id VARCHAR(50) NOT NULL,
    make VARCHAR(100) NOT NULL,
    model VARCHAR(100) NOT NULL,
    year INT DEFAULT 2024,
    mileage_kmpl DECIMAL(5,2) NOT NULL DEFAULT 30.00,
    fuel_tank_capacity_litres DECIMAL(5,2) NOT NULL DEFAULT 15.00,
    is_default TINYINT(1) NOT NULL DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 3. Routes Table
CREATE TABLE IF NOT EXISTS routes (
    id VARCHAR(50) PRIMARY KEY,
    title VARCHAR(150) NOT NULL,
    start_location_name VARCHAR(150) NOT NULL,
    destination_name VARCHAR(150) NOT NULL,
    type ENUM('SCENIC', 'FASTEST') NOT NULL,
    distance_km DECIMAL(6,2) NOT NULL,
    duration_minutes INT NOT NULL,
    scenic_score INT NOT NULL DEFAULT 5,
    twisty_score INT NOT NULL DEFAULT 5,
    road_conditions VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 4. Route Waypoints Table
CREATE TABLE IF NOT EXISTS route_waypoints (
    id VARCHAR(50) PRIMARY KEY,
    route_id VARCHAR(50) NOT NULL,
    name VARCHAR(150) NOT NULL,
    address VARCHAR(255) DEFAULT NULL,
    latitude DECIMAL(10,7) NOT NULL,
    longitude DECIMAL(10,7) NOT NULL,
    is_stopover TINYINT(1) NOT NULL DEFAULT 0,
    is_scenic_viewpoint TINYINT(1) NOT NULL DEFAULT 0,
    order_index INT NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 5. Rides History Table
CREATE TABLE IF NOT EXISTS rides_history (
    id VARCHAR(50) PRIMARY KEY,
    user_id VARCHAR(50) NOT NULL,
    title VARCHAR(150) NOT NULL,
    date VARCHAR(50) NOT NULL,
    distance_km DECIMAL(6,2) NOT NULL,
    duration_minutes INT NOT NULL,
    avg_speed_kmh DECIMAL(5,2) NOT NULL,
    fuel_cost_inr DECIMAL(7,2) NOT NULL,
    route_type ENUM('SCENIC', 'FASTEST') NOT NULL,
    bike_model VARCHAR(100) NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 6. Fuel Stations Table
CREATE TABLE IF NOT EXISTS fuel_stations (
    id VARCHAR(50) PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    brand VARCHAR(50) NOT NULL,
    address VARCHAR(255) NOT NULL,
    distance_km DECIMAL(5,2) NOT NULL,
    latitude DECIMAL(10,7) DEFAULT NULL,
    longitude DECIMAL(10,7) DEFAULT NULL,
    is_open_24_hours TINYINT(1) NOT NULL DEFAULT 1,
    has_air_water TINYINT(1) NOT NULL DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 7. Fuel Prices Table
CREATE TABLE IF NOT EXISTS fuel_prices (
    id INT AUTO_INCREMENT PRIMARY KEY,
    fuel_type VARCHAR(20) NOT NULL DEFAULT 'petrol',
    city VARCHAR(50) NOT NULL DEFAULT 'Pune',
    price_per_litre DECIMAL(6,2) NOT NULL DEFAULT 104.50,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 8. Road Hazards Table
CREATE TABLE IF NOT EXISTS road_hazards (
    id VARCHAR(50) PRIMARY KEY,
    user_id VARCHAR(50) NOT NULL,
    hazard_type VARCHAR(50) NOT NULL,
    description TEXT NOT NULL,
    latitude DECIMAL(10,7) NOT NULL,
    longitude DECIMAL(10,7) NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 9. Group Rides Table
CREATE TABLE IF NOT EXISTS group_rides (
    id VARCHAR(50) PRIMARY KEY,
    creator_id VARCHAR(50) NOT NULL,
    title VARCHAR(150) NOT NULL,
    destination VARCHAR(150) NOT NULL,
    ride_date VARCHAR(50) NOT NULL,
    max_riders INT NOT NULL DEFAULT 10,
    current_riders INT NOT NULL DEFAULT 1,
    description TEXT DEFAULT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 10. Emergency Contacts Table
CREATE TABLE IF NOT EXISTS emergency_contacts (
    id VARCHAR(50) PRIMARY KEY,
    user_id VARCHAR(50) NOT NULL,
    contact_name VARCHAR(100) NOT NULL,
    phone_number VARCHAR(20) NOT NULL,
    relationship VARCHAR(50) DEFAULT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 11. Bike Maintenance Logs Table
CREATE TABLE IF NOT EXISTS bike_maintenance (
    id VARCHAR(50) PRIMARY KEY,
    bike_id VARCHAR(50) NOT NULL,
    service_type VARCHAR(100) NOT NULL,
    odometer_km DECIMAL(8,2) NOT NULL,
    service_date VARCHAR(50) NOT NULL,
    cost_inr DECIMAL(8,2) NOT NULL DEFAULT 0.00,
    notes TEXT DEFAULT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Sample Data Ingestion
INSERT IGNORE INTO fuel_prices (id, fuel_type, city, price_per_litre) VALUES (1, 'petrol', 'Pune', 104.50);

INSERT IGNORE INTO fuel_stations (id, name, brand, address, distance_km, is_open_24_hours, has_air_water) VALUES
('fs_1', 'Shell Highway Station', 'Shell', 'NH-48 Km 34', 3.20, 1, 1),
('fs_2', 'HP Auto Energy Point', 'HPCL', 'Lonavala Bypass Rd', 8.50, 1, 1),
('fs_3', 'Indian Oil Express Fuel', 'IOCL', 'Mountain Pass Junction', 14.10, 1, 0),
('fs_4', 'BPCL Rider Oasis', 'BPCL', 'Ghat Exit Km 92', 22.00, 0, 1);
