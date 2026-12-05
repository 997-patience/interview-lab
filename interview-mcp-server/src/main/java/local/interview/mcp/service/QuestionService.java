package local.interview.mcp.service;

import local.interview.mcp.pojo.Question;

import java.util.List;
import java.util.Optional;

public interface QuestionService {
    List<Question> search(String keyword);

    Optional<Question> findById(String id);
}
