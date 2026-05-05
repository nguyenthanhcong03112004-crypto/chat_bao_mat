-- Database: securechat
CREATE DATABASE IF NOT EXISTS securechat CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE securechat;

-- Set default charset for the session
SET NAMES utf8mb4;
SET CHARACTER SET utf8mb4;

-- Bảng người dùng
CREATE TABLE IF NOT EXISTS users (
  id INT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(50) UNIQUE NOT NULL,
  email VARCHAR(100) UNIQUE NOT NULL,
  password_hash VARCHAR(64) DEFAULT '',
  public_key TEXT,
  encrypted_private_key TEXT,
  role ENUM('admin', 'client') DEFAULT 'client',
  status ENUM('online', 'offline', 'banned') DEFAULT 'offline',
  avatar_path VARCHAR(255) DEFAULT '',
  avatar_url VARCHAR(255) DEFAULT '',
  cover_url VARCHAR(255) DEFAULT '',
  bio TEXT,
  coins INT DEFAULT 0,
  birth_date DATE,
  phone_number VARCHAR(20),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  last_seen TIMESTAMP NULL DEFAULT NULL,
  google_id VARCHAR(100) DEFAULT NULL,
  metadata JSON -- Store extra fields (thừa dữ liệu vẫn insert được)
);

-- Fix: Cập nhật các cột còn thiếu cho bảng users cũ
ALTER TABLE users ADD COLUMN IF NOT EXISTS avatar_url VARCHAR(255) DEFAULT '';
ALTER TABLE users ADD COLUMN IF NOT EXISTS cover_url VARCHAR(255) DEFAULT '';
ALTER TABLE users ADD COLUMN IF NOT EXISTS bio TEXT;
ALTER TABLE users ADD COLUMN IF NOT EXISTS birth_date DATE;
ALTER TABLE users ADD COLUMN IF NOT EXISTS phone_number VARCHAR(20);
ALTER TABLE users ADD COLUMN IF NOT EXISTS metadata JSON;

-- Bảng tin nhắn
CREATE TABLE IF NOT EXISTS messages (
  id INT AUTO_INCREMENT PRIMARY KEY,
  sender_id INT NOT NULL,
  receiver_id INT DEFAULT NULL,
  group_id INT DEFAULT NULL,
  content TEXT, 
  content_type ENUM('text','image','audio','file','drive_link') DEFAULT 'text',
  file_path VARCHAR(255) DEFAULT '',
  file_hash VARCHAR(64) DEFAULT '',
  is_seen TINYINT(1) DEFAULT 0,
  sent_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  reply_to_message_id INT DEFAULT NULL,
  metadata JSON, 
  FOREIGN KEY (sender_id) REFERENCES users(id) ON DELETE CASCADE,
  FOREIGN KEY (reply_to_message_id) REFERENCES messages(id) ON DELETE SET NULL
);
ALTER TABLE messages ADD COLUMN IF NOT EXISTS metadata JSON;

-- Bảng nhóm
CREATE TABLE IF NOT EXISTS groups_ (
  id INT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100) NOT NULL DEFAULT 'Unnamed Group',
  creator_id INT NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  metadata JSON,
  FOREIGN KEY (creator_id) REFERENCES users(id) ON DELETE CASCADE
);
ALTER TABLE groups_ ADD COLUMN IF NOT EXISTS metadata JSON;

-- Bảng thành viên nhóm
CREATE TABLE IF NOT EXISTS group_members (
  group_id INT,
  user_id INT,
  joined_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  metadata JSON,
  PRIMARY KEY (group_id, user_id),
  FOREIGN KEY (group_id) REFERENCES groups_(id) ON DELETE CASCADE,
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
ALTER TABLE group_members ADD COLUMN IF NOT EXISTS metadata JSON;

-- Bảng vật phẩm cửa hàng
CREATE TABLE IF NOT EXISTS shop_items (
  id INT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100) NOT NULL,
  price INT NOT NULL,
  icon VARCHAR(10),
  category ENUM('VIP', 'Theme', 'Sticker', 'Khác') DEFAULT 'Khác',
  is_active TINYINT(1) DEFAULT 1,
  metadata JSON
);
ALTER TABLE shop_items ADD COLUMN IF NOT EXISTS metadata JSON;

-- Bảng tủ đồ người dùng
CREATE TABLE IF NOT EXISTS user_items (
  user_id INT,
  item_id INT,
  is_equipped TINYINT(1) DEFAULT 0,
  purchased_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  metadata JSON,
  PRIMARY KEY (user_id, item_id),
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  FOREIGN KEY (item_id) REFERENCES shop_items(id) ON DELETE CASCADE
);
ALTER TABLE user_items ADD COLUMN IF NOT EXISTS metadata JSON;

-- Bảng bài viết (Feed)
CREATE TABLE IF NOT EXISTS posts (
  id INT AUTO_INCREMENT PRIMARY KEY,
  author_id INT NOT NULL,
  content TEXT, 
  type ENUM('text', 'image', 'video', 'file') DEFAULT 'text',
  image_path VARCHAR(255) DEFAULT '',
  visibility ENUM('public', 'friends', 'private') DEFAULT 'public',
  is_pinned TINYINT(1) DEFAULT 0,
  view_count INT DEFAULT 0, 
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  metadata JSON,
  FOREIGN KEY (author_id) REFERENCES users(id) ON DELETE CASCADE
);
ALTER TABLE posts ADD COLUMN IF NOT EXISTS view_count INT DEFAULT 0;
ALTER TABLE posts ADD COLUMN IF NOT EXISTS metadata JSON;

-- Bảng báo cáo vi phạm
CREATE TABLE IF NOT EXISTS reports (
  id INT AUTO_INCREMENT PRIMARY KEY,
  reporter_id INT NOT NULL,
  reported_user_id INT,
  target_type ENUM('user', 'post', 'comment', 'message') NOT NULL,
  target_id INT,
  reason VARCHAR(255) NOT NULL,
  details TEXT,
  status ENUM('pending', 'resolved', 'dismissed') DEFAULT 'pending',
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  metadata JSON,
  FOREIGN KEY (reporter_id) REFERENCES users(id) ON DELETE CASCADE
);
ALTER TABLE reports ADD COLUMN IF NOT EXISTS metadata JSON;

-- Bảng vai trò và quyền hạn
CREATE TABLE IF NOT EXISTS roles (
  id INT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(50) UNIQUE NOT NULL,
  permissions TEXT, 
  color_hex VARCHAR(7) DEFAULT '#6B7280',
  metadata JSON
);
ALTER TABLE roles ADD COLUMN IF NOT EXISTS color_hex VARCHAR(7) DEFAULT '#6B7280';
ALTER TABLE roles ADD COLUMN IF NOT EXISTS metadata JSON;

-- Ràng buộc cho bảng cũ
ALTER TABLE users ADD COLUMN IF NOT EXISTS role_id INT;
ALTER TABLE users ADD FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE SET NULL;

-- Seed data for Roles
INSERT IGNORE INTO roles (id, name, permissions, color_hex) VALUES 
(1, 'Super Admin', 'all', '#DC2626'),
(2, 'Moderator', 'manage_users,manage_content,handle_reports', '#3B82F6'),
(3, 'Support', 'view_logs,reply_tickets', '#6B7280');

-- Bảng thích bài viết
CREATE TABLE IF NOT EXISTS post_likes (
  post_id INT NOT NULL,
  user_id INT NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  metadata JSON,
  PRIMARY KEY (post_id, user_id),
  FOREIGN KEY (post_id) REFERENCES posts(id) ON DELETE CASCADE,
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
ALTER TABLE post_likes ADD COLUMN IF NOT EXISTS metadata JSON;

-- Bảng bình luận bài viết
CREATE TABLE IF NOT EXISTS post_comments (
  id INT AUTO_INCREMENT PRIMARY KEY,
  post_id INT NOT NULL,
  user_id INT NOT NULL,
  content TEXT, 
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  metadata JSON,
  FOREIGN KEY (post_id) REFERENCES posts(id) ON DELETE CASCADE,
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
ALTER TABLE post_comments ADD COLUMN IF NOT EXISTS metadata JSON;

-- Bảng thích bình luận
CREATE TABLE IF NOT EXISTS comment_likes (
  comment_id INT NOT NULL,
  user_id INT NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  metadata JSON,
  PRIMARY KEY (comment_id, user_id),
  FOREIGN KEY (comment_id) REFERENCES post_comments(id) ON DELETE CASCADE,
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
ALTER TABLE comment_likes ADD COLUMN IF NOT EXISTS metadata JSON;

-- Bảng thông báo (Notifications)
CREATE TABLE IF NOT EXISTS notifications (
  id INT AUTO_INCREMENT PRIMARY KEY,
  user_id INT NOT NULL,
  type VARCHAR(50) NOT NULL,
  content TEXT,
  is_read TINYINT(1) DEFAULT 0,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  metadata JSON,
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
ALTER TABLE notifications ADD COLUMN IF NOT EXISTS metadata JSON;

-- Bảng bạn bè (Friendships)
CREATE TABLE IF NOT EXISTS friendships (
  user_id1 INT NOT NULL,
  user_id2 INT NOT NULL,
  status ENUM('pending', 'accepted', 'rejected', 'blocked') DEFAULT 'pending',
  action_user_id INT NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  metadata JSON,
  PRIMARY KEY (user_id1, user_id2),
  FOREIGN KEY (user_id1) REFERENCES users(id) ON DELETE CASCADE,
  FOREIGN KEY (user_id2) REFERENCES users(id) ON DELETE CASCADE,
  CHECK (user_id1 < user_id2)
);
ALTER TABLE friendships ADD COLUMN IF NOT EXISTS metadata JSON;

-- Bảng Log hệ thống (System Logs)
CREATE TABLE IF NOT EXISTS system_logs (
  id INT AUTO_INCREMENT PRIMARY KEY,
  user_id INT,
  action VARCHAR(255) NOT NULL,
  details TEXT,
  ip_address VARCHAR(45),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  metadata JSON,
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
);

-- Seed data for Posts
INSERT IGNORE INTO posts (id, author_id, content, type, is_pinned, view_count) VALUES 
(1, 1, 'Chào mừng các bạn đến với SecureMultiChat v2.0! Hãy trải nghiệm bảo mật tối đa.', 'text', 1, 100);

-- Update admin user to Super Admin role
UPDATE users SET role_id = 1 WHERE username = 'admin' OR id = 1;

-- Seed data for Notifications
INSERT IGNORE INTO notifications (user_id, type, content, is_read) VALUES 
(1, 'SYSTEM', 'Hệ thống đã cập nhật lên phiên bản 2.0 thành công.', 0),
(1, 'POST_LIKE', 'Người dùng "DemoUser" đã thích bài viết của bạn.', 0),
(1, 'COMMENT', 'Bạn có bình luận mới trong bài viết "Bảo mật 2026".', 1);

-- Seed data for System Logs
INSERT IGNORE INTO system_logs (user_id, action, details, ip_address) VALUES 
(1, 'LOGIN', 'Admin logged into dashboard', '127.0.0.1'),
(1, 'UPDATE_SCHEMA', 'Added metadata columns to all tables', '127.0.0.1');
