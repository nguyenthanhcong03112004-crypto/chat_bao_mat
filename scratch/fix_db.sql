-- SQL Fix for SecureMultiChat Posts Table
USE securechat;

-- Add visibility column to posts table if it doesn't exist
ALTER TABLE posts ADD COLUMN IF NOT EXISTS visibility ENUM('public', 'friends', 'private') DEFAULT 'public' AFTER image_path;

-- Ensure is_pinned column exists (just in case)
ALTER TABLE posts ADD COLUMN IF NOT EXISTS is_pinned TINYINT(1) DEFAULT 0 AFTER visibility;

-- Update existing posts to be public if they were missing visibility
UPDATE posts SET visibility = 'public' WHERE visibility IS NULL;
