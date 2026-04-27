package server.repository;

import server.model.HistoryEntry;
import java.util.List;

public interface HistoryRepository extends Repository<HistoryEntry, Integer> {
    List<HistoryEntry> findByIssueId(int issueId);
}
