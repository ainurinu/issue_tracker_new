package server.repository;

import server.model.Comment;
import java.util.List;

public interface CommentRepository extends Repository<Comment, Integer> {
    List<Comment> findByIssueId(int issueId);
}
