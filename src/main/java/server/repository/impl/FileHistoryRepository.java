package server.repository.impl;

import server.model.HistoryEntry;
import server.repository.HistoryRepository;
import java.util.List;
import java.util.stream.Collectors;

public class FileHistoryRepository extends AbstractFileRepository<HistoryEntry>
        implements HistoryRepository {

    public FileHistoryRepository(String dataDir) {
        super(dataDir + "/history.ser");
    }

    @Override
    public List<HistoryEntry> findByIssueId(int issueId) {
        return store.values().stream()
                .filter(h -> h.getIssueId() == issueId)
                .sorted((a, b) -> a.getCreatedAt().compareTo(b.getCreatedAt()))
                .collect(Collectors.toList());
    }
}
