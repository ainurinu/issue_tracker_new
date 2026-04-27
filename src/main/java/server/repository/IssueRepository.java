package server.repository;

import server.model.Issue;
import common.enums.IssueStatus;
import common.enums.Priority;
import java.util.List;

public interface IssueRepository extends Repository<Issue, Integer> {
    List<Issue> findByStatus(IssueStatus status);
    List<Issue> findByAssignee(String username);
    List<Issue> findByReporter(String username);
    List<Issue> findByPriority(Priority priority);
    List<Issue> findByProject(String projectName);
    List<Issue> search(String keyword);
}
