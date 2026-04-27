package server.network;

import server.repository.HistoryRepository;
import server.repository.UserRepository;
import server.service.AuthService;
import server.service.CommentService;
import server.service.IssueService;

/**
 * Simple dependency container passed to each ClientHandler.
 */
public class ServiceRegistry {
    private final AuthService authService;
    private final IssueService issueService;
    private final CommentService commentService;
    private final HistoryRepository historyRepository;
    private final UserRepository userRepository;

    public ServiceRegistry(AuthService authService, IssueService issueService,
                           CommentService commentService, HistoryRepository historyRepository,
                           UserRepository userRepository) {
        this.authService = authService;
        this.issueService = issueService;
        this.commentService = commentService;
        this.historyRepository = historyRepository;
        this.userRepository = userRepository;
    }

    public AuthService getAuthService() { return authService; }
    public IssueService getIssueService() { return issueService; }
    public CommentService getCommentService() { return commentService; }
    public HistoryRepository getHistoryRepository() { return historyRepository; }
    public UserRepository getUserRepository() { return userRepository; }
}
