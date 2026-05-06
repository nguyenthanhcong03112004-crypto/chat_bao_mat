-- SQL Migration Script for SecureMultiChat v2.5 (Comprehensive 16 Tables)
CREATE DATABASE IF NOT EXISTS securechat CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE securechat;

SET NAMES utf8mb4;
SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";

-- 1. ROLES (Quyền hạn)
CREATE TABLE IF NOT EXISTS roles (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    permissions TEXT,
    color_hex VARCHAR(7) DEFAULT '#6B7280',
    status VARCHAR(20) DEFAULT 'active'
);
-- Fix: Đảm bảo các cột mới tồn tại trong bảng cũ
ALTER TABLE roles ADD COLUMN IF NOT EXISTS color_hex VARCHAR(7) DEFAULT '#6B7280';
ALTER TABLE roles ADD COLUMN IF NOT EXISTS status VARCHAR(20) DEFAULT 'active';

-- 2. USERS (Người dùng)
CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role_id INT,
    role VARCHAR(20) DEFAULT 'client', 
    bio TEXT,
    avatar_url VARCHAR(255),
    cover_url VARCHAR(255),
    coins INT DEFAULT 0,
    status ENUM('online', 'offline', 'banned') DEFAULT 'offline',
    birth_date DATE,
    phone_number VARCHAR(20),
    google_id VARCHAR(100) DEFAULT NULL,
    public_key TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE SET NULL
);
-- Fix: Đảm bảo các cột mới cho users
ALTER TABLE users ADD COLUMN IF NOT EXISTS role_id INT DEFAULT NULL;
ALTER TABLE users ADD COLUMN IF NOT EXISTS role VARCHAR(20) DEFAULT 'client';
ALTER TABLE users ADD COLUMN IF NOT EXISTS coins INT DEFAULT 0;
ALTER TABLE users ADD COLUMN IF NOT EXISTS avatar_url VARCHAR(255);
ALTER TABLE users ADD COLUMN IF NOT EXISTS google_id VARCHAR(100) DEFAULT NULL;
ALTER TABLE users ADD COLUMN IF NOT EXISTS phone_number VARCHAR(20);
ALTER TABLE users ADD COLUMN IF NOT EXISTS bio TEXT;

-- 3. MESSAGES (Tin nhắn)
CREATE TABLE IF NOT EXISTS messages (
    id INT AUTO_INCREMENT PRIMARY KEY,
    sender_id INT NOT NULL,
    receiver_id INT DEFAULT NULL,
    group_id INT DEFAULT NULL,
    content TEXT,
    content_type ENUM('text','image','audio','file','drive_link') DEFAULT 'text',
    is_seen TINYINT(1) DEFAULT 0,
    reply_to_message_id INT DEFAULT NULL,
    sent_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (sender_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (reply_to_message_id) REFERENCES messages(id) ON DELETE SET NULL
);
-- Fix: Đảm bảo cột reply_to_message_id
ALTER TABLE messages ADD COLUMN IF NOT EXISTS reply_to_message_id INT DEFAULT NULL;
ALTER TABLE messages MODIFY COLUMN content_type ENUM('text','image','audio','file','drive_link') DEFAULT 'text';
ALTER TABLE messages ADD COLUMN IF NOT EXISTS is_unsent TINYINT(1) DEFAULT 0;
ALTER TABLE messages ADD COLUMN IF NOT EXISTS is_pinned TINYINT(1) DEFAULT 0;

-- 4. GROUPS (Nhóm chat)
CREATE TABLE IF NOT EXISTS groups_ (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    creator_id INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (creator_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 5. GROUP_MEMBERS (Thành viên nhóm)
CREATE TABLE IF NOT EXISTS group_members (
    group_id INT,
    user_id INT,
    joined_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (group_id, user_id),
    FOREIGN KEY (group_id) REFERENCES groups_(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 6. POSTS (Bài viết)
CREATE TABLE IF NOT EXISTS posts (
    id INT AUTO_INCREMENT PRIMARY KEY,
    author_id INT NOT NULL,
    content TEXT,
    type ENUM('text', 'image', 'video', 'file') DEFAULT 'text',
    view_count INT DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (author_id) REFERENCES users(id) ON DELETE CASCADE
);
ALTER TABLE posts ADD COLUMN IF NOT EXISTS type ENUM('text', 'image', 'video', 'file') DEFAULT 'text';

-- 7. POST_LIKES (Thích bài viết)
CREATE TABLE IF NOT EXISTS post_likes (
    post_id INT NOT NULL,
    user_id INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (post_id, user_id),
    FOREIGN KEY (post_id) REFERENCES posts(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 8. POST_COMMENTS (Bình luận)
CREATE TABLE IF NOT EXISTS post_comments (
    id INT AUTO_INCREMENT PRIMARY KEY,
    post_id INT NOT NULL,
    user_id INT NOT NULL,
    content TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (post_id) REFERENCES posts(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 9. COMMENT_LIKES (Thích bình luận)
CREATE TABLE IF NOT EXISTS comment_likes (
    comment_id INT NOT NULL,
    user_id INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (comment_id, user_id),
    FOREIGN KEY (comment_id) REFERENCES post_comments(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 10. FRIENDSHIPS (Bạn bè)
CREATE TABLE IF NOT EXISTS friendships (
    user_id1 INT NOT NULL,
    user_id2 INT NOT NULL,
    status ENUM('pending', 'accepted', 'rejected', 'blocked') DEFAULT 'pending',
    action_user_id INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id1, user_id2),
    FOREIGN KEY (user_id1) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id2) REFERENCES users(id) ON DELETE CASCADE
);

-- 11. NOTIFICATIONS (Thông báo)
CREATE TABLE IF NOT EXISTS notifications (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    type VARCHAR(50) NOT NULL,
    content TEXT,
    is_read TINYINT(1) DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 12. REPORTS (Báo cáo)
CREATE TABLE IF NOT EXISTS reports (
    id INT AUTO_INCREMENT PRIMARY KEY,
    reporter_id INT NOT NULL,
    reported_user_id INT,
    target_type ENUM('user', 'post', 'comment', 'message') NOT NULL,
    target_id INT,
    reason TEXT,
    status ENUM('pending', 'resolved', 'dismissed') DEFAULT 'pending',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (reporter_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 13. SHOP_ITEMS (Cửa hàng)
CREATE TABLE IF NOT EXISTS shop_items (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    price INT NOT NULL,
    icon VARCHAR(10),
    category ENUM('VIP', 'Theme', 'Sticker', 'Other') DEFAULT 'Other',
    is_active TINYINT(1) DEFAULT 1
);

-- 14. USER_ITEMS (Tủ đồ)
CREATE TABLE IF NOT EXISTS user_items (
    user_id INT,
    item_id INT,
    is_equipped TINYINT(1) DEFAULT 0,
    purchased_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, item_id),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (item_id) REFERENCES shop_items(id) ON DELETE CASCADE
);

-- 15. SYSTEM_LOGS (Nhật ký)
CREATE TABLE IF NOT EXISTS system_logs (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT,
    action VARCHAR(255) NOT NULL,
    details TEXT,
    ip_address VARCHAR(45),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
);

-- 16. USER_SETTINGS (Cài đặt cá nhân)
CREATE TABLE IF NOT EXISTS user_settings (
    user_id INT PRIMARY KEY,
    dark_mode TINYINT(1) DEFAULT 0,
    notifications_enabled TINYINT(1) DEFAULT 1,
    language VARCHAR(5) DEFAULT 'vi',
    privacy_status ENUM('public', 'private') DEFAULT 'public',
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- --- SEEDING DATA ---
INSERT IGNORE INTO roles (id, name, permissions, color_hex) VALUES 
(1, 'Super Admin', 'all', '#DC2626'),
(2, 'Moderator', 'manage_users,manage_reports', '#3B82F6'),
(3, 'User', 'send_message,create_group,post_feed', '#10B981');

-- Đảm bảo có AI Bot (ID 0)
INSERT IGNORE INTO users (id, username, email, password_hash, role_id, role, status) 
VALUES (0, '🤖 SecureBot AI', 'ai@secure.bot', 'system_generated', 3, 'bot', 'online');

INSERT IGNORE INTO shop_items (name, price, icon, category) VALUES 
('Huy hiệu VIP', 500, '👑', 'VIP'),
('Giao diện Dark Blue', 200, '🎨', 'Theme'),
('Bộ Sticker Cute', 100, '🐱', 'Sticker');

SET SQL_MODE = "";

-- 17. HIDDEN_MESSAGES
CREATE TABLE IF NOT EXISTS hidden_messages (
    user_id INT NOT NULL,
    message_id INT NOT NULL,
    PRIMARY KEY (user_id, message_id),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (message_id) REFERENCES messages(id) ON DELETE CASCADE
);

-- 18. SAVED_MESSAGES
CREATE TABLE IF NOT EXISTS saved_messages (
    user_id INT NOT NULL,
    message_id INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, message_id),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (message_id) REFERENCES messages(id) ON DELETE CASCADE
);
