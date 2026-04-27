package common.dto;

import java.io.Serializable;
import java.time.LocalDateTime;

public class HistoryEntryDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private int id;
    private int issueId;
    private String changedByUsername;
    private String fieldChanged;
    private String oldValue;
    private String newValue;
    private LocalDateTime changedAt;

    public HistoryEntryDTO() {}

    public HistoryEntryDTO(int id, int issueId, String changedByUsername,
                           String fieldChanged, String oldValue, String newValue,
                           LocalDateTime changedAt) {
        this.id = id;
        this.issueId = issueId;
        this.changedByUsername = changedByUsername;
        this.fieldChanged = fieldChanged;
        this.oldValue = oldValue;
        this.newValue = newValue;
        this.changedAt = changedAt;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getIssueId() { return issueId; }
    public void setIssueId(int issueId) { this.issueId = issueId; }
    public String getChangedByUsername() { return changedByUsername; }
    public void setChangedByUsername(String u) { this.changedByUsername = u; }
    public String getFieldChanged() { return fieldChanged; }
    public void setFieldChanged(String f) { this.fieldChanged = f; }
    public String getOldValue() { return oldValue; }
    public void setOldValue(String v) { this.oldValue = v; }
    public String getNewValue() { return newValue; }
    public void setNewValue(String v) { this.newValue = v; }
    public LocalDateTime getChangedAt() { return changedAt; }
    public void setChangedAt(LocalDateTime t) { this.changedAt = t; }
}
