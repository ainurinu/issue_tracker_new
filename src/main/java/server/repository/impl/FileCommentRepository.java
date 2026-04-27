package server.repository.impl;

import server.model.Comment;
import server.repository.CommentRepository;
import java.util.List;
import java.util.stream.Collectors;

public class FileCommentRepository extends AbstractFileRepository<Comment>
        implements CommentRepository {

    public FileCommentRepository(String dataDir) {
        super(dataDir + "/comments.ser");
    }

    @Override
    public List<Comment> findByIssueId(int issueId) {
        return store.values().stream()
                .filter(c -> c.getIssueId() == issueId)
                .sorted((a, b) -> a.getCreatedAt().compareTo(b.getCreatedAt()))
                .collect(Collectors.toList());
    }
}
