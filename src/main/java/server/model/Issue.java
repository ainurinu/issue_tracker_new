package server.model;

import common.enums.IssueStatus;
import common.enums.Priority;
import common.dto.IssueDTO;

import java.util.ArrayList;
import java.util.List;

/**
 * Core domain entity representing a task/ticket.
 * Contains state machine logic for status transitions.
 */
public class Issue extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private String title;
    private String description;
    private IssueStatus status;
    private Priority priority;
    private String projectName;
    private User reporter;
    private User assignee;
    private List<Comment> comments;
    private List<HistoryEntry> history;

    public Issue() {
        super();
        this.status = IssueStatus.TODO;
        this.priority = Priority.MEDIUM;
        this.comments = new ArrayList<>();
        this.history = new ArrayList<>();
    }

    public Issue(int id, String title, String description, Priority priority,
                 String projectName, User reporter) {
        super(id);
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.projectName = projectName;
        this.reporter = reporter;
        this.status = IssueStatus.TODO;
        this.comments = new ArrayList<>();
        this.history = new ArrayList<>();
    }

    /**
     * State machine: validates legal status transitions.
     * TODO → IN_PROGRESS, BLOCKED
     * IN_PROGRESS → DONE, BLOCKED
     * BLOCKED → IN_PROGRESS, TODO
     * DONE → (terminal, only ADMIN can reopen)
     */
    public boolean canTransitionTo(IssueStatus newStatus) {
        if (this.status == newStatus) return false;
        switch (this.status) {
            case TODO:        return newStatus == IssueStatus.IN_PROGRESS || newStatus == IssueStatus.BLOCKED;
            case IN_PROGRESS: return newStatus == IssueStatus.DONE || newStatus == IssueStatus.BLOCKED;
            case BLOCKED:     return newStatus == IssueStatus.IN_PROGRESS || newStatus == IssueStatus.TODO;
            case DONE:        return false; // terminal — only Admin bypass
            default:          return false;
        }
    }

    public IssueDTO toDTO() {
        IssueDTO dto = new IssueDTO();
        dto.setId(id);
        dto.setTitle(title);
        dto.setDescription(description);
        dto.setStatus(status);
        dto.setPriority(priority);
        dto.setProjectName(projectName);
        dto.setCreatedAt(createdAt);
        dto.setUpdatedAt(updatedAt);
        if (reporter != null)  dto.setReporterUsername(reporter.getUsername());
        if (assignee != null)  dto.setAssigneeUsername(assignee.getUsername());
        return dto;
    }

    @Override
    public String toLogString() {
        return "Issue{id=" + id + ", title='" + title + "', status=" + status + ", priority=" + priority + "}";
    }

    // --- Getters / Setters ---
    public String getTitle() { return title; }
    public void setTitle(String t) { this.title = t; }
    public String getDescription() { return description; }
    public void setDescription(String d) { this.description = d; }
    public IssueStatus getStatus() { return status; }
    public void setStatus(IssueStatus s) { this.status = s; }
    public Priority getPriority() { return priority; }
    public void setPriority(Priority p) { this.priority = p; }
    public String getProjectName() { return projectName; }
    public void setProjectName(String p) { this.projectName = p; }
    public User getReporter() { return reporter; }
    public void setReporter(User u) { this.reporter = u; }
    public User getAssignee() { return assignee; }
    public void setAssignee(User u) { this.assignee = u; }
    public List<Comment> getComments() { return comments; }
    public void setComments(List<Comment> c) { this.comments = c; }
    public List<HistoryEntry> getHistory() { return history; }
    public void setHistory(List<HistoryEntry> h) { this.history = h; }
}
