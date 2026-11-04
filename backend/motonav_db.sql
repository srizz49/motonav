-- ==========================================================
-- Database: motonav_db (MotoNav Production Schema)
-- ==========================================================
CREATE DATABASE IF NOT EXISTS `motonav_db` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `motonav_db`;

-- 1. Users Table
CREATE TABLE IF NOT EXISTS `users` (
    `id` VARCHAR(50) NOT NULL PRIMARY KEY,
    `name` VARCHAR(100) NOT NULL,
    `email` VARCHAR(150) NOT NULL UNIQUE,
    `password_hash` VARCHAR(255) NOT NULL,
    `profile_image_url` VARCHAR(255) NULL,
    `bio` TEXT NULL,
    `token` VARCHAR(255) NULL,
    `token_expiry` DATETIME NULL,
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX `idx_users_email` (`email`),
    INDEX `idx_users_token` (`token`)
) ENGINE=InnoDB;

-- 2. Bikes (Garage) Table
CREATE TABLE IF NOT EXISTS `bikes` (
    `id` VARCHAR(50) NOT NULL PRIMARY KEY,
    `user_id` VARCHAR(50) NOT NULL,
    `make` VARCHAR(100) NOT NULL,
    `model` VARCHAR(100) NOT NULL,
    `year` INT NULL,
    `mileage_kmpl` DECIMAL(5, 2) NOT NULL DEFAULT 30.00,
    `fuel_tank_capacity_litres` DECIMAL(5, 2) NOT NULL DEFAULT 15.00,
    `is_default` BOOLEAN NOT NULL DEFAULT FALSE,
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 3. Scenic Places Table
CREATE TABLE IF NOT EXISTS `scenic_places` (
    `id` VARCHAR(50) NOT NULL PRIMARY KEY,
    `name` VARCHAR(150) NOT NULL,
    `category` VARCHAR(50) NOT NULL,
    `description` TEXT NOT NULL,
    `image_url` VARCHAR(255) NOT NULL,
    `rating` DECIMAL(3, 2) NOT NULL DEFAULT 4.5,
    `review_count` INT NOT NULL DEFAULT 0,
    `distance_km` DECIMAL(6, 2) NOT NULL DEFAULT 0.0,
    `latitude` DECIMAL(10, 7) NOT NULL,
    `longitude` DECIMAL(10, 7) NOT NULL,
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 4. User Saved Places (Many-to-Many)
CREATE TABLE IF NOT EXISTS `saved_places` (
    `user_id` VARCHAR(50) NOT NULL,
    `place_id` VARCHAR(50) NOT NULL,
    `saved_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`user_id`, `place_id`),
    FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`place_id`) REFERENCES `scenic_places`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 5. Routes Table
CREATE TABLE IF NOT EXISTS `routes` (
    `id` VARCHAR(50) NOT NULL PRIMARY KEY,
    `title` VARCHAR(150) NOT NULL,
    `start_location_name` VARCHAR(150) NOT NULL,
    `destination_name` VARCHAR(150) NOT NULL,
    `type` ENUM('SCENIC', 'FASTEST') NOT NULL,
    `distance_km` DECIMAL(6, 2) NOT NULL,
    `duration_minutes` INT NOT NULL,
    `scenic_score` INT NOT NULL DEFAULT 5,
    `twisty_score` INT NOT NULL DEFAULT 5,
    `road_conditions` VARCHAR(255) NOT NULL,
    `description` TEXT NOT NULL,
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 6. Route Waypoints Table
CREATE TABLE IF NOT EXISTS `route_waypoints` (
    `id` VARCHAR(50) NOT NULL PRIMARY KEY,
    `route_id` VARCHAR(50) NOT NULL,
    `name` VARCHAR(150) NOT NULL,
    `address` VARCHAR(255) NULL,
    `latitude` DECIMAL(10, 7) NOT NULL,
    `longitude` DECIMAL(10, 7) NOT NULL,
    `is_stopover` BOOLEAN NOT NULL DEFAULT FALSE,
    `is_scenic_viewpoint` BOOLEAN NOT NULL DEFAULT FALSE,
    `order_index` INT NOT NULL DEFAULT 0,
    FOREIGN KEY (`route_id`) REFERENCES `routes`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 7. Rides History Table
CREATE TABLE IF NOT EXISTS `rides_history` (
    `id` VARCHAR(50) NOT NULL PRIMARY KEY,
    `user_id` VARCHAR(50) NOT NULL,
    `title` VARCHAR(150) NOT NULL,
    `date` VARCHAR(50) NOT NULL,
    `distance_km` DECIMAL(6, 2) NOT NULL,
    `duration_minutes` INT NOT NULL,
    `avg_speed_kmh` DECIMAL(5, 2) NOT NULL,
    `fuel_cost_inr` DECIMAL(7, 2) NOT NULL,
    `route_type` ENUM('SCENIC', 'FASTEST') NOT NULL,
    `bike_model` VARCHAR(100) NOT NULL,
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 8. Photo Posts Table
CREATE TABLE IF NOT EXISTS `photo_posts` (
    `id` VARCHAR(50) NOT NULL PRIMARY KEY,
    `user_id` VARCHAR(50) NOT NULL,
    `image_url` VARCHAR(255) NOT NULL,
    `caption` TEXT NOT NULL,
    `location_name` VARCHAR(150) NOT NULL,
    `latitude` DECIMAL(10, 7) NOT NULL,
    `longitude` DECIMAL(10, 7) NOT NULL,
    `tags` VARCHAR(255) NULL,
    `timestamp_display` VARCHAR(50) NOT NULL,
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 9. Fuel Stations Table
CREATE TABLE IF NOT EXISTS `fuel_stations` (
    `id` VARCHAR(50) NOT NULL PRIMARY KEY,
    `name` VARCHAR(150) NOT NULL,
    `brand` VARCHAR(50) NOT NULL,
    `address` VARCHAR(255) NOT NULL,
    `distance_km` DECIMAL(5, 2) NOT NULL,
    `latitude` DECIMAL(10, 7) NULL,
    `longitude` DECIMAL(10, 7) NULL,
    `is_open_24_hours` BOOLEAN NOT NULL DEFAULT TRUE,
    `has_air_water` BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

-- 10. Live Fuel Price Reference Table
CREATE TABLE IF NOT EXISTS `fuel_prices` (
    `id` INT AUTO_INCREMENT PRIMARY KEY,
    `fuel_type` VARCHAR(20) NOT NULL DEFAULT 'petrol',
    `city` VARCHAR(50) NOT NULL DEFAULT 'Pune',
    `price_per_litre` DECIMAL(6, 2) NOT NULL DEFAULT 104.50,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- Seed Reference Places & Routes (Independent of user)
INSERT INTO `scenic_places` (`id`, `name`, `category`, `description`, `image_url`, `rating`, `review_count`, `distance_km`, `latitude`, `longitude`) VALUES
('place_1', 'Western Ghats Twisty Loop', 'Mountain Pass', 'Sweeping curves, hairpin turns, and dense fog during monsoons. Premier motorcycle destination.', 'https://picsum.photos/id/1018/800/400', 4.9, 312, 48.0, 18.5204, 73.8567),
('place_2', 'Malshej Ghat Viewpoint', 'Viewpoint', 'Waterfall cascading directly onto the mountain road. Epic photography spots.', 'https://picsum.photos/id/1015/800/400', 4.8, 245, 85.0, 19.3400, 73.7800),
('place_3', 'Tamhini Ghat Canyon', 'Waterfall Pass', 'Lush valley road with cliffside views and continuous winding tarmac.', 'https://picsum.photos/id/1043/800/400', 4.7, 189, 62.0, 18.4700, 73.4300),
('place_4', 'Valley Edge Pitstop', 'Biker Pitstop', 'Famous tea and snack joint popular among morning Sunday riders.', 'https://picsum.photos/id/1060/800/400', 4.6, 98, 34.0, 18.6000, 73.7000)
ON DUPLICATE KEY UPDATE `name`=VALUES(`name`);

INSERT INTO `routes` (`id`, `title`, `start_location_name`, `destination_name`, `type`, `distance_km`, `duration_minutes`, `scenic_score`, `twisty_score`, `road_conditions`, `description`) VALUES
('route_scenic', 'Western Ghats Twisties & Waterfalls', 'Pune City', 'Mahabaleshwar Peak', 'SCENIC', 142.50, 195, 9, 9, 'Smooth mountain curves, 12 hairpin bends, lush scenic vistas', 'Selected for maximum riding enjoyment with sweeping valley views and motorcycling hotspots.'),
('route_fastest', 'NH-48 Express Corridor', 'Pune City', 'Mahabaleshwar Peak', 'FASTEST', 120.00, 145, 5, 4, '4-lane dual carriageway highway, bypass roads', 'Optimized for minimal transit time and straight highway cruising.')
ON DUPLICATE KEY UPDATE `title`=VALUES(`title`);

INSERT INTO `route_waypoints` (`id`, `route_id`, `name`, `address`, `latitude`, `longitude`, `is_stopover`, `is_scenic_viewpoint`, `order_index`) VALUES
('wp_1', 'route_scenic', 'Lonavala Viewpoint', 'NH 48, Lonavala', 18.7557000, 73.4091000, 1, 1, 0),
('wp_2', 'route_scenic', 'Khandala Hairpin Bend', 'Ghat Section', 18.7610000, 73.3762000, 0, 1, 1),
('wp_3', 'route_scenic', 'Tiger Point Refreshments', 'Amby Valley Rd', 18.6942000, 73.3812000, 1, 1, 2)
ON DUPLICATE KEY UPDATE `name`=VALUES(`name`);

INSERT INTO `fuel_stations` (`id`, `name`, `brand`, `address`, `distance_km`, `is_open_24_hours`, `has_air_water`) VALUES
('fs_1', 'Shell Highway Station', 'Shell', 'NH-48 Km 34', 3.20, 1, 1),
('fs_2', 'HP Auto Energy Point', 'HPCL', 'Lonavala Bypass Rd', 8.50, 1, 1),
('fs_3', 'Indian Oil Express Fuel', 'IOCL', 'Mountain Pass Junction', 14.10, 1, 1),
('fs_4', 'BPCL Rider Oasis', 'BPCL', 'Ghat Exit Km 92', 22.00, 1, 1)
ON DUPLICATE KEY UPDATE `name`=VALUES(`name`);

INSERT INTO `fuel_prices` (`id`, `fuel_type`, `city`, `price_per_litre`) VALUES
(1, 'petrol', 'Pune', 104.50)
ON DUPLICATE KEY UPDATE `price_per_litre`=VALUES(`price_per_litre`);

