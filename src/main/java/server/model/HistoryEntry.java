package server.model;

import common.dto.HistoryEntryDTO;

public class HistoryEntry extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private int issueId;
    private User changedBy;
    private String fieldChanged;
    private String oldValue;
    private String newValue;

    public HistoryEntry() { super(); }

    public HistoryEntry(int id, int issueId, User changedBy,
                        String fieldChanged, String oldValue, String newValue) {
        super(id);
        this.issueId = issueId;
        this.changedBy = changedBy;
        this.fieldChanged = fieldChanged;
        this.oldValue = oldValue;
        this.newValue = newValue;
    }

    public HistoryEntryDTO toDTO() {
        return new HistoryEntryDTO(id, issueId,
                changedBy != null ? changedBy.getUsername() : "system",
                fieldChanged, oldValue, newValue, createdAt);
    }

    @Override
    public String toLogString() {
        return "HistoryEntry{issueId=" + issueId + ", field=" + fieldChanged +
                ", " + oldValue + " -> " + newValue + "}";
    }

    public int getIssueId() { return issueId; }
    public void setIssueId(int i) { this.issueId = i; }
    public User getChangedBy() { return changedBy; }
    public void setChangedBy(User u) { this.changedBy = u; }
    public String getFieldChanged() { return fieldChanged; }
    public void setFieldChanged(String f) { this.fieldChanged = f; }
    public String getOldValue() { return oldValue; }
    public void setOldValue(String v) { this.oldValue = v; }
    public String getNewValue() { return newValue; }
    public void setNewValue(String v) { this.newValue = v; }
}
