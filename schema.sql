-- # ==============================================================================
-- # Project Title: CraveGo – Smart & Quick Food Ordering System
-- # Database Schema Specification (v2.0)
-- # Member Responsibility: # Member 1 (Database Architecture & Administration)
-- # ==============================================================================

CREATE DATABASE IF NOT EXISTS cravego_db;
USE cravego_db;

-- 1. Users Table (Customers and Administrators)
-- # Member 1: User & Authentication management (PBKDF2-HMAC-SHA256 hashes)
CREATE TABLE IF NOT EXISTS users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    role ENUM('CUSTOMER', 'ADMIN') DEFAULT 'CUSTOMER',
    phone VARCHAR(20),
    saved_address VARCHAR(255) DEFAULT '',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 2. Categories Table
-- # Member 2: Menu categorization
CREATE TABLE IF NOT EXISTS categories (
    category_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    description VARCHAR(255)
);

-- 3. Menu Items Table
-- # Member 2: Menu & food item catalog
CREATE TABLE IF NOT EXISTS menu_items (
    item_id INT AUTO_INCREMENT PRIMARY KEY,
    category_id INT NOT NULL,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    base_price DECIMAL(10, 2) NOT NULL,
    is_veg BOOLEAN DEFAULT TRUE,
    is_available BOOLEAN DEFAULT TRUE,
    FOREIGN KEY (category_id) REFERENCES categories(category_id) ON DELETE CASCADE
);

-- 4. Inventory Table
-- # Member 1: Stock tracking and inventory alerts
CREATE TABLE IF NOT EXISTS inventory (
    inventory_id INT AUTO_INCREMENT PRIMARY KEY,
    item_id INT NOT NULL UNIQUE,
    stock_quantity INT NOT NULL DEFAULT 0,
    low_stock_threshold INT NOT NULL DEFAULT 5,
    last_updated TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (item_id) REFERENCES menu_items(item_id) ON DELETE CASCADE
);

-- 5. Orders Table
-- # Member 3: Order processing and status tracking
CREATE TABLE IF NOT EXISTS orders (
    order_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT,
    customer_name VARCHAR(100) NOT NULL,
    customer_phone VARCHAR(20),
    total_amount DECIMAL(10, 2) NOT NULL,
    packaging_fee DECIMAL(10, 2) DEFAULT 0.00,
    delivery_fee DECIMAL(10, 2) DEFAULT 0.00,
    tax_amount DECIMAL(10, 2) NOT NULL,
    discount_amount DECIMAL(10, 2) DEFAULT 0.00,
    applied_coupon VARCHAR(50) DEFAULT 'NONE',
    final_amount DECIMAL(10, 2) NOT NULL,
    payment_method VARCHAR(30) DEFAULT 'CASH',
    order_status ENUM('PLACED', 'PREPARING', 'READY', 'OUT_FOR_DELIVERY', 'DELIVERED', 'CANCELLED') DEFAULT 'PLACED',
    order_type ENUM('DINE_IN', 'TAKEAWAY', 'DELIVERY') DEFAULT 'DINE_IN',
    special_instructions TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE SET NULL
);

-- 6. Order Items Table
-- # Member 3: Order line items and meal customization
CREATE TABLE IF NOT EXISTS order_items (
    order_item_id INT AUTO_INCREMENT PRIMARY KEY,
    order_id INT NOT NULL,
    item_id INT NOT NULL,
    item_name VARCHAR(100) NOT NULL,
    quantity INT NOT NULL,
    unit_price DECIMAL(10, 2) NOT NULL,
    customization_details VARCHAR(255),
    subtotal DECIMAL(10, 2) NOT NULL,
    FOREIGN KEY (order_id) REFERENCES orders(order_id) ON DELETE CASCADE,
    FOREIGN KEY (item_id) REFERENCES menu_items(item_id)
);

-- 7. Promo Coupons Table
-- # Member 3: Dynamic coupon management & single-use rules
CREATE TABLE IF NOT EXISTS coupons (
    coupon_code VARCHAR(50) PRIMARY KEY,
    discount_type ENUM('PERCENT', 'FLAT') NOT NULL,
    discount_value DECIMAL(10, 2) NOT NULL,
    max_discount DECIMAL(10, 2) DEFAULT 0.00,
    min_order_amount DECIMAL(10, 2) DEFAULT 0.00,
    single_use_per_user BOOLEAN DEFAULT FALSE,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 8. Coupon Usage Tracking Table
CREATE TABLE IF NOT EXISTS coupon_usage (
    usage_id INT AUTO_INCREMENT PRIMARY KEY,
    coupon_code VARCHAR(50) NOT NULL,
    user_id INT NOT NULL,
    used_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uniq_coupon_user (coupon_code, user_id),
    FOREIGN KEY (coupon_code) REFERENCES coupons(coupon_code) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- 9. Order Ratings & Reviews Table
CREATE TABLE IF NOT EXISTS order_ratings (
    rating_id INT AUTO_INCREMENT PRIMARY KEY,
    order_id INT NOT NULL UNIQUE,
    user_id INT,
    stars INT NOT NULL,
    comment VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (order_id) REFERENCES orders(order_id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE SET NULL
);

-- 10. User Favorites Table
CREATE TABLE IF NOT EXISTS user_favorites (
    user_id INT NOT NULL,
    item_id INT NOT NULL,
    PRIMARY KEY (user_id, item_id),
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
    FOREIGN KEY (item_id) REFERENCES menu_items(item_id) ON DELETE CASCADE
);

-- Initial Mock Data Seed
INSERT INTO categories (category_id, name, description) VALUES
(1, 'Burgers & Wraps', 'Gourmet burgers and fresh artisanal wraps'),
(2, 'Pizzas & Pastas', 'Wood-fired pizzas and creamy hand-crafted pasta'),
(3, 'Beverages', 'Refreshing mocktails, craft sodas, and hot coffee'),
(4, 'Desserts', 'Decadent sweet treats and pastries')
ON DUPLICATE KEY UPDATE name=VALUES(name);

INSERT INTO menu_items (item_id, category_id, name, description, base_price, is_veg, is_available) VALUES
(101, 1, 'Classic Cheesy Burger', 'Grilled patty with cheddar cheese, lettuce, and secret sauce', 149.00, TRUE, TRUE),
(102, 1, 'Smoky BBQ Chicken Burger', 'Crispy chicken breast with smoked bbq glaze and pickles', 199.00, FALSE, TRUE),
(103, 1, 'Crispy Paneer Tikka Wrap', 'Tandoori paneer rolled with onions and mint chutney', 129.00, TRUE, TRUE),
(104, 2, 'Margherita Basil Pizza', 'Fresh mozzarella, basil leaves, and san marzano tomato sauce', 249.00, TRUE, TRUE),
(105, 2, 'Fiery Peri-Peri Chicken Pizza', 'Spicy grilled chicken with peri-peri drizzle and bell peppers', 329.00, FALSE, TRUE),
(106, 2, 'Creamy Alfredo Penne', 'Rich white sauce pasta tossed with sauteed mushrooms', 219.00, TRUE, TRUE),
(107, 3, 'Iced Caramel Macchiato', 'Cold espresso layered with vanilla and salted caramel', 119.00, TRUE, TRUE),
(108, 3, 'Fresh Mint Mojito', 'Crushed mint, lime wedges, and sparkling soda', 89.00, TRUE, TRUE),
(109, 4, 'Warm Chocolate Lava Cake', 'Gooey dark chocolate center served hot', 139.00, TRUE, TRUE),
(110, 4, 'New York Cheesecake Slice', 'Classic baked cheesecake with blueberry compote', 169.00, TRUE, TRUE)
ON DUPLICATE KEY UPDATE name=VALUES(name);

INSERT INTO inventory (item_id, stock_quantity, low_stock_threshold) VALUES
(101, 25, 5),
(102, 20, 5),
(103, 15, 4),
(104, 18, 5),
(105, 12, 3),
(106, 14, 4),
(107, 30, 8),
(108, 40, 10),
(109, 10, 3),
(110, 8, 2)
ON DUPLICATE KEY UPDATE stock_quantity=VALUES(stock_quantity);

-- Seeded users with PBKDF2-HMAC-SHA256 salted password hashes
-- Default passwords: admin -> admin123 | customer1 -> pass123 | shubham -> crave123
INSERT INTO users (username, password_hash, full_name, role, phone, saved_address) VALUES
('admin', 'pbkdf2$65536$a8ZhGjV3ZgfAM0VA7xHi0Q==$pE3z0RDw/flJkJhGgjAKobqXXiFrma8vf30sXNMQ584=', 'System Administrator', 'ADMIN', '9876543210', ''),
('customer1', 'pbkdf2$65536$O6rHVkinORb6vpoNgUdYeA==$r4d2MiQJOPt2RGdxcALcIFWiE6rZhlGilxL6oyK4Who=', 'Alex Morgan', 'CUSTOMER', '9123456780', '221B Baker Street, Bengaluru'),
('shubham', 'pbkdf2$65536$OZ0mVM/vXACJJNP9YB/XxA==$tjhei/bk8c64k3YZViLiO4wQLdbT6HsDZirgNQO5R4E=', 'Shubham', 'CUSTOMER', '9988776655', '')
ON DUPLICATE KEY UPDATE full_name=VALUES(full_name);

-- Seeded Promo Coupons
INSERT INTO coupons (coupon_code, discount_type, discount_value, max_discount, min_order_amount, single_use_per_user, is_active) VALUES
('CRAVE50', 'PERCENT', 50.00, 100.00, 0.00, TRUE, TRUE),
('FLAT20', 'PERCENT', 20.00, 0.00, 0.00, FALSE, TRUE),
('MEAL100', 'FLAT', 100.00, 100.00, 500.00, FALSE, TRUE)
ON DUPLICATE KEY UPDATE discount_value=VALUES(discount_value);
