package server.service.impl;

import server.model.Comment;
import server.model.User;
import server.repository.CommentRepository;
import server.repository.IssueRepository;
import server.service.CommentService;
import server.service.ServiceException;
import server.util.AppLogger;

import java.util.List;

public class CommentServiceImpl implements CommentService {

    private final CommentRepository commentRepository;
    private final IssueRepository issueRepository;

    public CommentServiceImpl(CommentRepository commentRepository, IssueRepository issueRepository) {
        this.commentRepository = commentRepository;
        this.issueRepository = issueRepository;
    }

    @Override
    public Comment addComment(int issueId, String text, User author) throws ServiceException {
        if (!issueRepository.exists(issueId)) throw new ServiceException("Issue #" + issueId + " not found");
        if (text == null || text.isBlank()) throw new ServiceException("Comment text cannot be empty");
        if (text.length() > 2000) throw new ServiceException("Comment too long (max 2000 chars)");

        Comment comment = new Comment(0, issueId, author, text.trim());
        commentRepository.save(comment);
        AppLogger.info("Comment added to issue #" + issueId + " by " + author.getUsername());
        return comment;
    }

    @Override
    public List<Comment> getComments(int issueId) throws ServiceException {
        if (!issueRepository.exists(issueId)) throw new ServiceException("Issue #" + issueId + " not found");
        return commentRepository.findByIssueId(issueId);
    }
}
