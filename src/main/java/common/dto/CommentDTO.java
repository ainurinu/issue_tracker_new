package common.dto;

import java.io.Serializable;
import java.time.LocalDateTime;

public class CommentDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private int id;
    private int issueId;
    private String authorUsername;
    private String text;
    private LocalDateTime createdAt;

    public CommentDTO() {}

    public CommentDTO(int id, int issueId, String authorUsername, String text, LocalDateTime createdAt) {
        this.id = id;
        this.issueId = issueId;
        this.authorUsername = authorUsername;
        this.text = text;
        this.createdAt = createdAt;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getIssueId() { return issueId; }
    public void setIssueId(int issueId) { this.issueId = issueId; }
    public String getAuthorUsername() { return authorUsername; }
    public void setAuthorUsername(String authorUsername) { this.authorUsername = authorUsername; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
