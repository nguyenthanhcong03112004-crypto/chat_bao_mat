package backend.model;

import java.sql.Timestamp;

public class Message {
    private int id;
    private int senderId;
    private Integer receiverId;
    private Integer groupId;
    private String content;
    private String contentType;
    private String filePath;
    private String fileHash;
    private boolean isSeen;
    private Timestamp sentAt;
    private Integer replyToMessageId;
    private boolean isUnsent;
    private boolean isPinned;

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    
    public int getSenderId() { return senderId; }
    public void setSenderId(int senderId) { this.senderId = senderId; }
    
    public Integer getReceiverId() { return receiverId; }
    public void setReceiverId(Integer receiverId) { this.receiverId = receiverId; }
    
    public Integer getGroupId() { return groupId; }
    public void setGroupId(Integer groupId) { this.groupId = groupId; }
    
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    
    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }
    
    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }
    
    public String getFileHash() { return fileHash; }
    public void setFileHash(String fileHash) { this.fileHash = fileHash; }
    
    public boolean isSeen() { return isSeen; }
    public void setSeen(boolean seen) { isSeen = seen; }
    
    public Timestamp getSentAt() { return sentAt; }
    public void setSentAt(Timestamp sentAt) { this.sentAt = sentAt; }

    public Integer getReplyToMessageId() { return replyToMessageId; }
    public void setReplyToMessageId(Integer replyToMessageId) { this.replyToMessageId = replyToMessageId; }
    
    public boolean isUnsent() { return isUnsent; }
    public void setUnsent(boolean isUnsent) { this.isUnsent = isUnsent; }
    
    public boolean isPinned() { return isPinned; }
    public void setPinned(boolean isPinned) { this.isPinned = isPinned; }
}
