-- SQL Migration Script for SecureMultiChat
-- Run these commands in your MySQL Manager (phpMyAdmin, Navicat, etc.)

USE securechat;

-- 1. Create Roles table
CREATE TABLE IF NOT EXISTS roles (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    permissions TEXT,
    status VARCHAR(20) DEFAULT 'active'
);

-- 2. Insert default roles if not exist
INSERT IGNORE INTO roles (name, permissions) VALUES 
('Super Admin', 'all'),
('Moderator', 'manage_users,manage_reports'),
('Support', 'view_logs,view_stats');

-- 3. Add role_id to users table if not exists
ALTER TABLE users ADD COLUMN IF NOT EXISTS role_id INT DEFAULT NULL;

-- 4. Create reports table
CREATE TABLE IF NOT EXISTS reports (
    id INT AUTO_INCREMENT PRIMARY KEY,
    reporter_id INT NOT NULL,
    reported_user_id INT,
    target_type VARCHAR(50), -- 'post', 'comment', 'user'
    target_id INT,
    reason TEXT,
    status VARCHAR(20) DEFAULT 'pending',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (reporter_id) REFERENCES users(id),
    FOREIGN KEY (reported_user_id) REFERENCES users(id)
);

-- 5. Add 'type' column to posts table
ALTER TABLE posts ADD COLUMN IF NOT EXISTS type VARCHAR(20) DEFAULT 'text';

-- 6. Add Profile columns to users table
ALTER TABLE users ADD COLUMN IF NOT EXISTS bio TEXT;
ALTER TABLE users ADD COLUMN IF NOT EXISTS avatar_url VARCHAR(255);
ALTER TABLE users ADD COLUMN IF NOT EXISTS cover_url VARCHAR(255);

-- 7. Create friendships table
CREATE TABLE IF NOT EXISTS friendships (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id1 INT NOT NULL,
    user_id2 INT NOT NULL,
    status ENUM('pending', 'accepted', 'rejected') DEFAULT 'pending',
    action_user_id INT NOT NULL, -- The user who sent or last acted on the request
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY (user_id1, user_id2),
    FOREIGN KEY (user_id1) REFERENCES users(id),
    FOREIGN KEY (user_id2) REFERENCES users(id)
);
-- 8. Add more Profile columns to users table
ALTER TABLE users ADD COLUMN IF NOT EXISTS birth_date DATE;
ALTER TABLE users ADD COLUMN IF NOT EXISTS phone_number VARCHAR(20);

-- 9. Add reply_to_message_id to messages table
ALTER TABLE messages ADD COLUMN IF NOT EXISTS reply_to_message_id INT DEFAULT NULL;
ALTER TABLE messages ADD FOREIGN KEY IF NOT EXISTS (reply_to_message_id) REFERENCES messages(id) ON DELETE SET NULL;

-- 10. Add Google integration columns
ALTER TABLE users ADD COLUMN IF NOT EXISTS google_id VARCHAR(100) DEFAULT NULL;
ALTER TABLE messages MODIFY COLUMN content_type ENUM('text','image','audio','file','drive_link') DEFAULT 'text';
