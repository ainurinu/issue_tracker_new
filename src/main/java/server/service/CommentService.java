package server.service;

import server.model.Comment;
import server.model.User;
import java.util.List;

public interface CommentService {
    Comment addComment(int issueId, String text, User author) throws ServiceException;
    List<Comment> getComments(int issueId) throws ServiceException;
}
