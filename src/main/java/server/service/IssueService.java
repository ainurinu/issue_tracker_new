package server.service;

import server.model.Issue;
import server.model.User;
import common.enums.IssueStatus;
import common.enums.Priority;
import java.util.List;

public interface IssueService {
    Issue createIssue(String title, String description, Priority priority,
                      String projectName, User reporter) throws ServiceException;
    Issue updateIssue(int issueId, String title, String description,
                      Priority priority, User actor) throws ServiceException;
    void deleteIssue(int issueId, User actor) throws ServiceException;
    Issue getIssue(int issueId) throws ServiceException;
    List<Issue> getAllIssues();
    void assignIssue(int issueId, String assigneeUsername, User actor) throws ServiceException;
    void changeStatus(int issueId, IssueStatus newStatus, User actor) throws ServiceException;
    List<Issue> searchIssues(String keyword, IssueStatus status, Priority priority,
                             String assignee, String project);
}
