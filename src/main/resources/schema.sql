CREATE DATABASE IF NOT EXISTS ndagani_pos;

USE ndagani_pos;

CREATE TABLE IF NOT EXISTS users(
user_id INT AUTO_INCREMENT PRIMARY KEY,
username VARCHAR(30) NOT NULL UNIQUE,
password_hash VARCHAR(255),
role ENUM('CASHIER','SUPERVISOR','ADMIN') NOT NULL
);

CREATE TABLE IF NOT EXISTS products(
product_id INT AUTO_INCREMENT PRIMARY KEY,
name VARCHAR(80) NOT NULL,
category VARCHAR(40) NOT NULL,
unit_price DECIMAL(10,2) NOT NULL,
stock INT NOT NULL,
reorder_level INT NOT NULL
);

CREATE TABLE IF NOT EXISTS sales(
sale_id INT AUTO_INCREMENT PRIMARY KEY,
user_id INT NOT NULL,
sale_time DATETIME NOT NULL,
payment_method ENUM('CASH','MPESA') NOT NULL,
mpesa_code VARCHAR(10) NOT NULL,
total DECIMAL(10,2) NOT NULL,
FOREIGN KEY(user_id) REFERENCES users(user_id)
);

CREATE TABLE IF NOT EXISTS sale_items(
sale_id INT NOT NULL,
product_id INT NOT NULL,
quantity INT NOT NULL,
line_total DECIMAL(10,2) NOT NULL,
PRIMARY KEY (sale_id, product_id),
FOREIGN KEY (sale_id) REFERENCES sales(sale_id),
FOREIGN KEY (product_id) REFERENCES products(product_id)
);

INSERT IGNORE INTO products (name, category, unit_price, stock, reorder_level) VALUES
('Maize Seed H614 2kg',                 'Seeds',        450.00,  24, 10),
('Maize DK 8031 2kg',                   'Seeds',        520.00,  30, 15),
('Bean Seed Rosecoco 1kg',              'Seeds',        280.00,  17, 15),
('Tomato Seed Money Maker 50g',         'Seeds',        500.00,  26, 20),
('Kale (Sukuma Wiki) Seed 100g',        'Seeds',        370.00,  48, 30),
('DAP Fertilizer 50kg',                 'Fertilizer',  4500.00,  35, 15),
('CAN Fertilizer 50kg',                 'Fertilizer',  3800.00,  22, 13),
('Urea 50kg',                           'Fertilizer',  4200.00,  36, 15),
('NPK 17:17:17 50kg',                   'Fertilizer',  3300.00,  45, 20),
('Dairy Meal 70kg',                     'Animal Feeds', 2800.00, 40, 20),
('Chick Mash 70kg',                     'Animal Feeds', 3700.00, 52, 20),
('Pig Finisher Meal 70kg',              'Animal Feeds', 2500.00, 54, 28),
('Maize Germ 70kg',                     'Animal Feeds', 2300.00, 40, 20),
('Oxytetracycline 20% Injection 100ml', 'Veterinary',    920.00,  8, 10),
('Ivermectin Dewormer 100ml',           'Veterinary',   1100.00, 33, 15),
('Multivitamin Poultry Booster 100g',   'Veterinary',   2200.00,  3, 25),
('Newcastle Disease Vaccine 100 doses', 'Veterinary',    800.00, 60, 30);
