package server.service.impl;

import common.enums.IssueStatus;
import common.enums.Priority;
import java.util.*;
import java.util.stream.Collectors;
import server.model.*;
import server.repository.*;
import server.service.IssueService;
import server.service.ServiceException;
import server.util.AppLogger;

/**
 * Business logic for issue management.
 * Enforces permissions, state machine transitions, and records history.
 */
public class IssueServiceImpl implements IssueService {

    private final IssueRepository issueRepository;
    private final UserRepository userRepository;
    private final HistoryRepository historyRepository;

    public IssueServiceImpl(IssueRepository issueRepository,
                             UserRepository userRepository,
                             HistoryRepository historyRepository) {
        this.issueRepository = issueRepository;
        this.userRepository = userRepository;
        this.historyRepository = historyRepository;
    }

    @Override
    public Issue createIssue(String title, String description, Priority priority,
                              String projectName, User reporter) throws ServiceException {
        if (!reporter.canCreateIssue()) throw new ServiceException("You don't have permission to create issues");
        if (title == null || title.isBlank()) throw new ServiceException("Issue title is required");
        if (title.length() > 200) throw new ServiceException("Title too long (max 200 chars)");
        if (projectName == null || projectName.isBlank()) throw new ServiceException("Project name is required");

        Issue issue = new Issue(0, title.trim(), description, priority, projectName.trim(), reporter);
        issueRepository.save(issue);

        recordHistory(issue, reporter, "created", null, "Issue created with status TODO");
        AppLogger.info("Issue created: " + issue.toLogString() + " by " + reporter.getUsername());
        return issue;
    }

    @Override
    public Issue updateIssue(int issueId, String title, String description,
                              Priority priority, User actor) throws ServiceException {
        Issue issue = getIssue(issueId);
        boolean isOwner = issue.getReporter() != null &&
                issue.getReporter().getUsername().equals(actor.getUsername());
        // Admin and Manager can edit any issue, User can only edit their own
        boolean canEdit = actor.canManageUsers() || actor.canAssignIssue() || isOwner;
        if (!canEdit) {
            throw new ServiceException("Only the reporter, manager or admin can edit this issue");
        }

        if (title != null && !title.isBlank()) {
            String oldTitle = issue.getTitle();
            issue.setTitle(title.trim());
            if (!oldTitle.equals(title.trim())) {
                recordHistory(issue, actor, "title", oldTitle, title.trim());
            }
        }
        if (description != null) {
            issue.setDescription(description);
        }
        if (priority != null && priority != issue.getPriority()) {
            recordHistory(issue, actor, "priority", issue.getPriority().name(), priority.name());
            issue.setPriority(priority);
        }

        issueRepository.save(issue);
        AppLogger.info("Issue updated: #" + issueId + " by " + actor.getUsername());
        return issue;
    }

    @Override
    public void deleteIssue(int issueId, User actor) throws ServiceException {
        if (!actor.canDeleteIssue()) throw new ServiceException("Insufficient permissions to delete issues");
        if (!issueRepository.exists(issueId)) throw new ServiceException("Issue #" + issueId + " not found");
        issueRepository.delete(issueId);
        AppLogger.info("Issue #" + issueId + " deleted by " + actor.getUsername());
    }

    @Override
    public Issue getIssue(int issueId) throws ServiceException {
        return issueRepository.findById(issueId)
                .orElseThrow(() -> new ServiceException("Issue #" + issueId + " not found"));
    }

    @Override
    public List<Issue> getAllIssues() {
        return issueRepository.findAll();
    }

    /** Returns issues filtered by user role — USER sees only their own reported issues */
    public List<Issue> getIssuesForUser(User actor) {
        if (actor.canSeeAllIssues()) {
            return issueRepository.findAll();
        }
        return issueRepository.findByReporter(actor.getUsername());
    }

    @Override
    public void assignIssue(int issueId, String assigneeUsername, User actor) throws ServiceException {
        if (!actor.canAssignIssue()) throw new ServiceException("You don't have permission to assign issues");
        Issue issue = getIssue(issueId);

        String oldAssignee = issue.getAssignee() != null ? issue.getAssignee().getUsername() : "unassigned";

        if (assigneeUsername == null || assigneeUsername.isBlank()) {
            issue.setAssignee(null);
            recordHistory(issue, actor, "assignee", oldAssignee, "unassigned");
        } else {
            User assignee = userRepository.findByUsername(assigneeUsername)
                    .orElseThrow(() -> new ServiceException("User '" + assigneeUsername + "' not found"));
            issue.setAssignee(assignee);
            recordHistory(issue, actor, "assignee", oldAssignee, assigneeUsername);
        }

        issueRepository.save(issue);
        AppLogger.info("Issue #" + issueId + " assigned to " + assigneeUsername + " by " + actor.getUsername());
    }

    @Override
    public void changeStatus(int issueId, IssueStatus newStatus, User actor) throws ServiceException {
        if (!actor.canChangeStatus()) throw new ServiceException("You don't have permission to change status");

        Issue issue = getIssue(issueId);
        IssueStatus oldStatus = issue.getStatus();

        // Admin and Manager can bypass state machine
        boolean canTransition = actor.canManageUsers() || actor.canAssignIssue() || issue.canTransitionTo(newStatus);

        if (!canTransition) {
            throw new ServiceException("Cannot transition from " + oldStatus.getDisplayName() +
                    " to " + newStatus.getDisplayName());
        }

        issue.setStatus(newStatus);
        issueRepository.save(issue);
        recordHistory(issue, actor, "status", oldStatus.name(), newStatus.name());
        AppLogger.info("Issue #" + issueId + " status: " + oldStatus + " -> " + newStatus +
                " by " + actor.getUsername());
    }

    @Override
    public List<Issue> searchIssues(String keyword, IssueStatus status,
                                     Priority priority, String assignee, String project) {
        // Start with all issues (ArrayList)
        List<Issue> result = issueRepository.findAll();

        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.toLowerCase();
            result = result.stream()
                    .filter(i -> i.getTitle().toLowerCase().contains(kw) ||
                            (i.getDescription() != null && i.getDescription().toLowerCase().contains(kw)))
                    .collect(Collectors.toList());
        }
        if (status != null) {
            result = result.stream().filter(i -> i.getStatus() == status).collect(Collectors.toList());
        }
        if (priority != null) {
            result = result.stream().filter(i -> i.getPriority() == priority).collect(Collectors.toList());
        }
        if (assignee != null && !assignee.isBlank()) {
            result = result.stream()
                    .filter(i -> i.getAssignee() != null &&
                            i.getAssignee().getUsername().equalsIgnoreCase(assignee))
                    .collect(Collectors.toList());
        }
        if (project != null && !project.isBlank()) {
            result = result.stream()
                    .filter(i -> i.getProjectName() != null &&
                            i.getProjectName().equalsIgnoreCase(project))
                    .collect(Collectors.toList());
        }
        return result;
    }

    private void recordHistory(Issue issue, User actor, String field, String oldVal, String newVal) {
        HistoryEntry entry = new HistoryEntry(0, issue.getId(), actor, field, oldVal, newVal);
        historyRepository.save(entry);
    }
}