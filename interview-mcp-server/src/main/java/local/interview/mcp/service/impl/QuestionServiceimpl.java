package local.interview.mcp.service.impl;

import local.interview.mcp.pojo.Question;
import local.interview.mcp.service.QuestionService;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class QuestionServiceimpl implements QuestionService {
    private final List<Question> questions;

    public QuestionServiceimpl(List<Question> questions) {
        this.questions = List.copyOf(questions);
    }

    @Override
    public List<Question> search(String keyword) {
        String query = keyword.strip().toLowerCase(Locale.ROOT);
        return questions.stream()
                .filter(question -> (question.topic() + " " + question.question())
                        .toLowerCase(Locale.ROOT).contains(query))
                .toList();
    }

    @Override
    public Optional<Question> findById(String id) {
        return questions.stream().filter(question -> question.id().equals(id)).findFirst();
    }
}
