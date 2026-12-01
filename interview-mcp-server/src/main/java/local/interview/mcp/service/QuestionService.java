package local.interview.mcp.service;

import local.interview.mcp.pojo.Question;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class QuestionService {
    private final List<Question> questions;

    public QuestionService(List<Question> questions) {
        this.questions = List.copyOf(questions);
    }

    public List<Question> search(String keyword) {
        String query = keyword.strip().toLowerCase(Locale.ROOT);
        return questions.stream()
                .filter(question -> (question.topic() + " " + question.question())
                        .toLowerCase(Locale.ROOT).contains(query))
                .toList();
    }

    public Optional<Question> findById(String id) {
        return questions.stream().filter(question -> question.id().equals(id)).findFirst();
    }
}
