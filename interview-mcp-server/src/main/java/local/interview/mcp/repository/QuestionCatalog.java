package local.interview.mcp.repository;

import local.interview.mcp.pojo.Question;

import java.util.List;

/** 内置面试示例题库。 */
public final class QuestionCatalog {
    private static final List<Question> QUESTIONS = List.of(
            new Question("java-01", "Java", "HashMap 的基本工作原理是什么？", "HashMap 通过键的哈希值定位桶；冲突时在桶内处理。理解扩容、equals 与 hashCode 的契约，以及线程安全边界。具体实现和树化条件应以所用 JDK 源码为准。"),
            new Question("java-02", "Java", "synchronized 和 volatile 有什么区别？", "volatile 可提供可见性及有序性方面的保证，但不能让复合读改写操作自动具备原子性；synchronized 通过互斥和内存可见性保护临界区。"),
            new Question("spring-01", "Spring Boot", "Spring 声明式事务为什么有时不生效？", "先检查事务管理器、异常回滚规则和调用路径；默认基于代理时，同一个对象内部直接调用被代理方法可能绕过事务拦截。"),
            new Question("mysql-01", "MySQL", "数据库索引为什么可以加快查询？", "索引提供辅助查找的数据结构，可能减少需要扫描的数据；是否使用索引和实际效果应结合执行计划、选择性与写入成本分析。"),
            new Question("redis-01", "Redis", "更新数据库时为什么要考虑缓存失效？", "数据库与缓存分别更新，执行顺序、并发读取或失败都可能导致旧数据；需要结合业务一致性要求设计失效、重试与过期策略。")
    );

    private QuestionCatalog() {
    }

    public static List<Question> questions() {
        return QUESTIONS;
    }
}
