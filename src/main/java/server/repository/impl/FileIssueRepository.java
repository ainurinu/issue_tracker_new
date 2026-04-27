package server.repository.impl;

import server.model.Issue;
import server.repository.IssueRepository;
import common.enums.IssueStatus;
import common.enums.Priority;

import java.util.List;
import java.util.stream.Collectors;

public class FileIssueRepository extends AbstractFileRepository<Issue>
        implements IssueRepository {

    public FileIssueRepository(String dataDir) {
        super(dataDir + "/issues.ser");
    }

    @Override
    public List<Issue> findByStatus(IssueStatus status) {
        return store.values().stream()
                .filter(i -> i.getStatus() == status)
                .collect(Collectors.toList());
    }

    @Override
    public List<Issue> findByAssignee(String username) {
        return store.values().stream()
                .filter(i -> i.getAssignee() != null &&
                        i.getAssignee().getUsername().equalsIgnoreCase(username))
                .collect(Collectors.toList());
    }

    @Override
    public List<Issue> findByReporter(String username) {
        return store.values().stream()
                .filter(i -> i.getReporter() != null &&
                        i.getReporter().getUsername().equalsIgnoreCase(username))
                .collect(Collectors.toList());
    }

    @Override
    public List<Issue> findByPriority(Priority priority) {
        return store.values().stream()
                .filter(i -> i.getPriority() == priority)
                .collect(Collectors.toList());
    }

    @Override
    public List<Issue> findByProject(String projectName) {
        return store.values().stream()
                .filter(i -> i.getProjectName() != null &&
                        i.getProjectName().equalsIgnoreCase(projectName))
                .collect(Collectors.toList());
    }

    @Override
    public List<Issue> search(String keyword) {
        String kw = keyword.toLowerCase();
        return store.values().stream()
                .filter(i -> i.getTitle().toLowerCase().contains(kw) ||
                        (i.getDescription() != null && i.getDescription().toLowerCase().contains(kw)) ||
                        (i.getProjectName() != null && i.getProjectName().toLowerCase().contains(kw)))
                .collect(Collectors.toList());
    }
}
