package com.example.knowledge.mapper;

import com.example.knowledge.pojo.DocumentChunk;
import com.example.knowledge.pojo.DocumentSummary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;

@Repository
public class DocumentMapper {
    private static final String SUMMARIES = """
            SELECT d.id, d.name, d.size, d.created_at, COUNT(c.id) AS chunk_count
            FROM documents d LEFT JOIN chunks c ON c.document_id = d.id
            """;
    private static final String GROUP_BY_DOCUMENT = " GROUP BY d.id, d.name, d.size, d.created_at";

    private static final RowMapper<DocumentSummary> SUMMARY_ROW = (row, index) -> new DocumentSummary(
            row.getLong("id"), row.getString("name"), row.getLong("size"), row.getInt("chunk_count"),
            row.getTimestamp("created_at").toInstant().toString());

    private final JdbcTemplate db;

    public DocumentMapper(JdbcTemplate db) {
        this.db = db;
    }

    public List<DocumentSummary> findAll() {
        return db.query(SUMMARIES + GROUP_BY_DOCUMENT + " ORDER BY d.id DESC", SUMMARY_ROW);
    }

    public DocumentSummary findById(long id) {
        return db.queryForObject(SUMMARIES + " WHERE d.id = ?" + GROUP_BY_DOCUMENT, SUMMARY_ROW, id);
    }

    public long insert(String name, long size) {
        return GeneratedKeyInsert.execute(db, "INSERT INTO documents(name, size) VALUES (?, ?)", name, size);
    }

    public void insertChunk(long documentId, int number, String content) {
        db.update("INSERT INTO chunks(document_id, chunk_no, content) VALUES (?, ?, ?)",
                documentId, number, content);
    }

    public boolean delete(long id) {
        return db.update("DELETE FROM documents WHERE id = ?", id) > 0;
    }

    public List<DocumentChunk> findAllChunks() {
        return db.query("""
                SELECT d.id, d.name, c.chunk_no, c.content
                FROM chunks c JOIN documents d ON c.document_id = d.id
                """, (row, index) -> new DocumentChunk(
                row.getLong("id"), row.getString("name"), row.getInt("chunk_no"), row.getString("content")));
    }

    public long countDocuments() {
        return Objects.requireNonNull(db.queryForObject("SELECT COUNT(*) FROM documents", Long.class));
    }

    public long countChunks() {
        return Objects.requireNonNull(db.queryForObject("SELECT COUNT(*) FROM chunks", Long.class));
    }
}
