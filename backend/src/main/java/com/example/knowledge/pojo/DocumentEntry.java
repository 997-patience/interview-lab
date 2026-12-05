package com.example.knowledge.pojo;

/** 待保存的资料，主键由 MyBatis 在插入后回填。 */
public class DocumentEntry {
    private Long id;
    private final String name;
    private final long size;

    public DocumentEntry(String name, long size) {
        this.name = name;
        this.size = size;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public long getSize() {
        return size;
    }
}
