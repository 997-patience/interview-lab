package com.example.knowledge.pojo;

/** 待保存的会话，主键由 MyBatis 在插入后回填。 */
public class Conversation {
    private Long id;
    private final String title;

    public Conversation(String title) {
        this.title = title;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }
}
