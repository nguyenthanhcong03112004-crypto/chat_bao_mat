package backend.repository;

import backend.util.Logger;
import backend.db.DatabaseManager;
import backend.model.Post;
import backend.model.Comment;
import java.sql.*;
import java.util.List;
import java.util.ArrayList;
import backend.model.Notification;
import backend.repository.NotificationRepository;

public class PostRepository {
    private NotificationRepository notifRepo = new NotificationRepository();

    public List<Post> getUserPosts(int userId, int viewerId) {
        List<Post> posts = new ArrayList<>();
        // Only show public posts or friends-only posts if viewer is friend
        String sql = "SELECT p.*, u.username, u.avatar_path as avatar_url, " +
                     "(SELECT COUNT(*) FROM post_likes WHERE post_id = p.id) as like_count, " +
                     "(SELECT COUNT(*) FROM post_comments WHERE post_id = p.id) as comment_count, " +
                     "(SELECT COUNT(*) FROM post_likes WHERE post_id = p.id AND user_id = ?) as is_liked " +
                     "FROM posts p " +
                     "JOIN users u ON p.author_id = u.id " +
                     "LEFT JOIN friendships f ON ((f.user_id1 = ? AND f.user_id2 = p.author_id) OR (f.user_id1 = p.author_id AND f.user_id2 = ?)) " +
                     "WHERE p.author_id = ? AND (p.visibility = 'public' OR p.author_id = ? OR (p.visibility = 'friends' AND f.status = 'accepted')) " +
                     "ORDER BY p.created_at DESC";
        
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, viewerId);
            stmt.setInt(2, viewerId);
            stmt.setInt(3, viewerId);
            stmt.setInt(4, userId);
            stmt.setInt(5, viewerId);
            
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    posts.add(mapResultSetToPost(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return posts;
    }

    public List<Post> getAllPosts(int currentUserId) {
        List<Post> posts = new ArrayList<>();
        // Complex SQL to handle privacy:
        // 1. All public posts
        // 2. All own posts
        // 3. Friends-only posts from people who are friends with currentUserId
        String sql = "SELECT p.*, u.username, u.avatar_path as avatar_url, " +
                     "(SELECT COUNT(*) FROM post_likes WHERE post_id = p.id) as like_count, " +
                     "(SELECT COUNT(*) FROM post_comments WHERE post_id = p.id) as comment_count, " +
                     "(SELECT COUNT(*) FROM post_likes WHERE post_id = p.id AND user_id = ?) as is_liked " +
                     "FROM posts p " +
                     "JOIN users u ON p.author_id = u.id " +
                     "LEFT JOIN friendships f ON ((f.user_id1 = ? AND f.user_id2 = p.author_id) OR (f.user_id1 = p.author_id AND f.user_id2 = ?)) " +
                     "WHERE p.visibility = 'public' " +
                     "OR p.author_id = ? " +
                     "OR (p.visibility = 'friends' AND f.status = 'accepted') " +
                     "ORDER BY p.is_pinned DESC, p.created_at DESC";
        
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, currentUserId);
            stmt.setInt(2, currentUserId);
            stmt.setInt(3, currentUserId);
            stmt.setInt(4, currentUserId);
            
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Post post = mapResultSetToPost(rs);
                    posts.add(post);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return posts;
    }

    public boolean addPost(Post post) {
        String sql = "INSERT INTO posts (author_id, content, type, image_path, visibility, is_pinned) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, post.getAuthorId());
            stmt.setString(2, post.getContent());
            stmt.setString(3, post.getType() != null ? post.getType() : "text");
            stmt.setString(4, post.getImagePath());
            stmt.setString(5, post.getVisibility() != null ? post.getVisibility() : "public");
            stmt.setBoolean(6, post.isPinned());
            
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean deletePost(int id) {
        String sql = "DELETE FROM posts WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    private Post mapResultSetToPost(ResultSet rs) throws SQLException {
        Post post = new Post();
        post.setId(rs.getInt("id"));
        post.setAuthorId(rs.getInt("author_id"));
        post.setAuthorName(rs.getString("username"));
        post.setAuthorAvatar(rs.getString("avatar_url"));
        post.setContent(rs.getString("content"));
        post.setType(rs.getString("type"));
        post.setImagePath(rs.getString("image_path"));
        post.setVisibility(rs.getString("visibility"));
        post.setPinned(rs.getBoolean("is_pinned"));
        post.setCreatedAt(rs.getTimestamp("created_at"));
        
        // Map new fields
        post.setLikeCount(rs.getInt("like_count"));
        post.setCommentCount(rs.getInt("comment_count"));
        post.setLikedByCurrentUser(rs.getInt("is_liked") > 0);
        post.setViewCount(rs.getInt("view_count"));
        return post;
    }

    public List<Post> getTrendingPosts(int limit) {
        List<Post> posts = new ArrayList<>();
        // Trending criteria: (likes * 3) + (comments * 2) + views
        String sql = "SELECT p.*, u.username, u.avatar_path as avatar_url, " +
                     "(SELECT COUNT(*) FROM post_likes WHERE post_id = p.id) as like_count, " +
                     "(SELECT COUNT(*) FROM post_comments WHERE post_id = p.id) as comment_count, " +
                     "0 as is_liked " + // Default to 0 for trending list if not logged in context
                     "FROM posts p " +
                     "JOIN users u ON p.author_id = u.id " +
                     "WHERE p.visibility = 'public' " +
                     "ORDER BY ((SELECT COUNT(*) FROM post_likes WHERE post_id = p.id) * 3 + (SELECT COUNT(*) FROM post_comments WHERE post_id = p.id) * 2 + p.view_count) DESC " +
                     "LIMIT ?";
        
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, limit);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    posts.add(mapResultSetToPost(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return posts;
    }

    public void incrementViewCount(int postId) {
        String sql = "UPDATE posts SET view_count = view_count + 1 WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, postId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public boolean toggleLike(int postId, int userId) {
        String checkSql = "SELECT COUNT(*) FROM post_likes WHERE post_id = ? AND user_id = ?";
        try (Connection conn = DatabaseManager.getConnection()) {
            boolean alreadyLiked = false;
            try (PreparedStatement stmt = conn.prepareStatement(checkSql)) {
                stmt.setInt(1, postId);
                stmt.setInt(2, userId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) alreadyLiked = true;
                }
            }

            if (alreadyLiked) {
                String deleteSql = "DELETE FROM post_likes WHERE post_id = ? AND user_id = ?";
                try (PreparedStatement stmt = conn.prepareStatement(deleteSql)) {
                    stmt.setInt(1, postId);
                    stmt.setInt(2, userId);
                    boolean success = stmt.executeUpdate() > 0;
                    if (success) Logger.dbLog(userId, "POST_UNLIKE", "Unliked post ID: " + postId);
                    return success;
                }
            } else {
                String insertSql = "INSERT INTO post_likes (post_id, user_id) VALUES (?, ?)";
                try (PreparedStatement stmt = conn.prepareStatement(insertSql)) {
                    stmt.setInt(1, postId);
                    stmt.setInt(2, userId);
                    if (stmt.executeUpdate() > 0) {
                        // Create notification for post author
                        try {
                            int authorId = getAuthorIdOfPost(postId);
                            if (authorId != userId) {
                                String userName = getUserNameById(postId); // Wait, this should be authorId or userId? getUserNameById(userId)
                                String userNameReal = getUserNameById(userId);
                                notifRepo.addNotification(new Notification(authorId, "LIKE", userNameReal + " đã thích bài viết của bạn."));
                            }
                        } catch (Exception e) {}
                        Logger.dbLog(userId, "POST_LIKE", "Liked post ID: " + postId);
                        return true;
                    }
                }
                return false;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean addComment(Comment comment) {
        String sql = "INSERT INTO post_comments (post_id, user_id, content) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, comment.getPostId());
            stmt.setInt(2, comment.getUserId());
            stmt.setString(3, comment.getContent());
            if (stmt.executeUpdate() > 0) {
                // Create notification for post author
                try {
                    int authorId = getAuthorIdOfPost(comment.getPostId());
                    if (authorId != comment.getUserId()) {
                        String userName = getUserNameById(comment.getUserId());
                        notifRepo.addNotification(new Notification(authorId, "COMMENT", userName + " đã bình luận: " + comment.getContent()));
                    }
                } catch (Exception e) {}
                Logger.dbLog(comment.getUserId(), "POST_COMMENT", "Commented on post ID: " + comment.getPostId());
                return true;
            }
            return false;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public List<Comment> getComments(int postId, int currentUserId) {
        List<Comment> comments = new ArrayList<>();
        String sql = "SELECT c.*, u.username, u.avatar_path, " +
                     "(SELECT COUNT(*) FROM comment_likes WHERE comment_id = c.id) as like_count, " +
                     "(SELECT COUNT(*) FROM comment_likes WHERE comment_id = c.id AND user_id = ?) as is_liked " +
                     "FROM post_comments c " +
                     "JOIN users u ON c.user_id = u.id " +
                     "WHERE c.post_id = ? ORDER BY c.created_at ASC";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, currentUserId);
            stmt.setInt(2, postId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Comment c = new Comment();
                    c.setId(rs.getInt("id"));
                    c.setPostId(rs.getInt("post_id"));
                    c.setUserId(rs.getInt("user_id"));
                    c.setUserName(rs.getString("username"));
                    c.setUserAvatar(rs.getString("avatar_path"));
                    c.setContent(rs.getString("content"));
                    c.setCreatedAt(rs.getTimestamp("created_at"));
                    c.setLikeCount(rs.getInt("like_count"));
                    c.setLikedByCurrentUser(rs.getInt("is_liked") > 0);
                    comments.add(c);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return comments;
    }

    public boolean toggleCommentLike(int commentId, int userId) {
        String checkSql = "SELECT COUNT(*) FROM comment_likes WHERE comment_id = ? AND user_id = ?";
        try (Connection conn = DatabaseManager.getConnection()) {
            boolean alreadyLiked = false;
            try (PreparedStatement stmt = conn.prepareStatement(checkSql)) {
                stmt.setInt(1, commentId);
                stmt.setInt(2, userId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) alreadyLiked = true;
                }
            }

            if (alreadyLiked) {
                String deleteSql = "DELETE FROM comment_likes WHERE comment_id = ? AND user_id = ?";
                try (PreparedStatement stmt = conn.prepareStatement(deleteSql)) {
                    stmt.setInt(1, commentId);
                    stmt.setInt(2, userId);
                    boolean success = stmt.executeUpdate() > 0;
                    if (success) Logger.dbLog(userId, "COMMENT_UNLIKE", "Unliked comment ID: " + commentId);
                    return success;
                }
            } else {
                String insertSql = "INSERT INTO comment_likes (comment_id, user_id) VALUES (?, ?)";
                try (PreparedStatement stmt = conn.prepareStatement(insertSql)) {
                    stmt.setInt(1, commentId);
                    stmt.setInt(2, userId);
                    boolean success = stmt.executeUpdate() > 0;
                    if (success) Logger.dbLog(userId, "COMMENT_LIKE", "Liked comment ID: " + commentId);
                    return success;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
    public int getPostCount(int userId) {
        String sql = "SELECT COUNT(*) FROM posts WHERE author_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    private int getAuthorIdOfPost(int postId) throws SQLException {
        String sql = "SELECT author_id FROM posts WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, postId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return rs.getInt("author_id");
            }
        }
        return -1;
    }

    private String getUserNameById(int userId) throws SQLException {
        String sql = "SELECT username FROM users WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return rs.getString("username");
            }
        }
        return "Ai \u0111\u00f3";
    }
}
