package server.model;

import common.dto.CommentDTO;

public class Comment extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private int issueId;
    private User author;
    private String text;

    public Comment() { super(); }

    public Comment(int id, int issueId, User author, String text) {
        super(id);
        this.issueId = issueId;
        this.author = author;
        this.text = text;
    }

    public CommentDTO toDTO() {
        return new CommentDTO(id, issueId, author != null ? author.getUsername() : "unknown",
                text, createdAt);
    }

    @Override
    public String toLogString() {
        return "Comment{id=" + id + ", issueId=" + issueId + ", author=" +
                (author != null ? author.getUsername() : "?") + "}";
    }

    public int getIssueId() { return issueId; }
    public void setIssueId(int i) { this.issueId = i; }
    public User getAuthor() { return author; }
    public void setAuthor(User a) { this.author = a; }
    public String getText() { return text; }
    public void setText(String t) { this.text = t; }
}
