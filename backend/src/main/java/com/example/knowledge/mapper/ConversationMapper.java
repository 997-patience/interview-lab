package com.example.knowledge.mapper;

import com.example.knowledge.pojo.ConversationSummary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;

@Repository
public class ConversationMapper {
    private static final RowMapper<ConversationSummary> CONVERSATION_ROW = (row, index) ->
            new ConversationSummary(row.getLong("id"), row.getString("title"),
                    row.getTimestamp("created_at").toInstant().toString());

    private final JdbcTemplate db;

    public ConversationMapper(JdbcTemplate db) {
        this.db = db;
    }

    public record MessageRow(long id, String role, String content, String sources, String createdAt) {
    }

    public List<ConversationSummary> findAll() {
        return db.query("SELECT id, title, created_at FROM conversations ORDER BY id DESC", CONVERSATION_ROW);
    }

    public ConversationSummary findById(long id) {
        return db.queryForObject("SELECT id, title, created_at FROM conversations WHERE id = ?",
                CONVERSATION_ROW, id);
    }

    public long insert(String title) {
        return GeneratedKeyInsert.execute(db, "INSERT INTO conversations(title) VALUES (?)", title);
    }

    public boolean exists(long id) {
        return Objects.requireNonNull(db.queryForObject(
                "SELECT COUNT(*) FROM conversations WHERE id = ?", Integer.class, id)) > 0;
    }

    public List<MessageRow> findMessages(long id) {
        return db.query("""
                SELECT id, role, content, sources, created_at
                FROM messages WHERE conversation_id = ? ORDER BY id
                """, (row, index) -> new MessageRow(
                row.getLong("id"), row.getString("role"), row.getString("content"), row.getString("sources"),
                row.getTimestamp("created_at").toInstant().toString()), id);
    }

    public List<String> findRecentMessageTexts(long id, int limit) {
        return db.query("""
                SELECT role, content FROM (
                    SELECT id, role, content FROM messages WHERE conversation_id = ? ORDER BY id DESC LIMIT ?
                ) recent_messages ORDER BY id
                """, (row, index) -> row.getString("role") + ": " + row.getString("content"), id, limit);
    }

    public void insertMessage(long id, String role, String content, String sources) {
        db.update("INSERT INTO messages(conversation_id, role, content, sources) VALUES (?, ?, ?, ?)",
                id, role, content, sources);
    }

    public void replaceTitle(long id, String oldTitle, String newTitle) {
        db.update("UPDATE conversations SET title = ? WHERE id = ? AND title = ?", newTitle, id, oldTitle);
    }

    public long countConversations() {
        return Objects.requireNonNull(db.queryForObject("SELECT COUNT(*) FROM conversations", Long.class));
    }

    public long countMessages() {
        return Objects.requireNonNull(db.queryForObject("SELECT COUNT(*) FROM messages", Long.class));
    }
}
