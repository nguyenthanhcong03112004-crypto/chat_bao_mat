package backend.controller;

import backend.model.Post;
import backend.model.Comment;
import backend.repository.PostRepository;
import java.util.List;

public class PostController {
    private PostRepository postRepository;

    public PostController() {
        this.postRepository = new PostRepository();
    }

    public List<Post> getAllPosts(int currentUserId) {
        return postRepository.getAllPosts(currentUserId);
    }

    public List<Post> getUserPosts(int userId, int viewerId) {
        return postRepository.getUserPosts(userId, viewerId);
    }

    public boolean createPost(int authorId, String content, String type, String imagePath, String visibility, boolean isPinned) {
        Post post = new Post();
        post.setAuthorId(authorId);
        post.setContent(content);
        post.setType(type);
        post.setImagePath(imagePath);
        post.setVisibility(visibility);
        post.setPinned(isPinned);
        return postRepository.addPost(post);
    }

    public boolean deletePost(int id) {
        return postRepository.deletePost(id);
    }

    public int getPostCount(int userId) {
        return postRepository.getPostCount(userId);
    }

    public boolean toggleLike(int postId, int userId) {
        return postRepository.toggleLike(postId, userId);
    }

    public boolean addComment(int postId, int userId, String content) {
        Comment comment = new Comment();
        comment.setPostId(postId);
        comment.setUserId(userId);
        comment.setContent(content);
        return postRepository.addComment(comment);
    }

    public List<Comment> getComments(int postId, int currentUserId) {
        return postRepository.getComments(postId, currentUserId);
    }

    public boolean toggleCommentLike(int commentId, int userId) {
        return postRepository.toggleCommentLike(commentId, userId);
    }

    public List<Post> getTrendingPosts(int limit) {
        return postRepository.getTrendingPosts(limit);
    }

    public void incrementViewCount(int postId) {
        postRepository.incrementViewCount(postId);
    }
}
