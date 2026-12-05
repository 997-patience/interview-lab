package com.example.knowledge.mapper;

import com.example.knowledge.mapper.typehandler.IsoTimestampTypeHandler;
import com.example.knowledge.pojo.Conversation;
import com.example.knowledge.pojo.ConversationSummary;
import org.apache.ibatis.annotations.Arg;
import org.apache.ibatis.annotations.ConstructorArgs;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.ResultMap;
import org.apache.ibatis.annotations.Results;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface ConversationMapper {

    record MessageRow(long id, String role, String content, String sources, String createdAt) {
    }

    record MessageText(String role, String content) {
    }

    @Select("select id, title, created_at from conversations order by id desc")
    @Results(id = "conversationSummary")
    @ConstructorArgs({
            @Arg(column = "id", javaType = long.class, id = true),
            @Arg(column = "title", javaType = String.class),
            @Arg(column = "created_at", javaType = String.class, typeHandler = IsoTimestampTypeHandler.class)
    })
    List<ConversationSummary> findAll();

    @Select("select id, title, created_at from conversations where id = #{id}")
    @ResultMap("conversationSummary")
    ConversationSummary findById(@Param("id") long id);

    /** 回填新建会话的编号。 */
    @Insert("insert into conversations(title) values(#{title})")
    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    int insert(Conversation conversation);

    @Select("select count(*) > 0 from conversations where id = #{id}")
    boolean exists(@Param("id") long id);

    @Select("""
            select id, role, content, sources, created_at
            from messages where conversation_id = #{id} order by id
            """)
    @ConstructorArgs({
            @Arg(column = "id", javaType = long.class, id = true),
            @Arg(column = "role", javaType = String.class),
            @Arg(column = "content", javaType = String.class),
            @Arg(column = "sources", javaType = String.class),
            @Arg(column = "created_at", javaType = String.class, typeHandler = IsoTimestampTypeHandler.class)
    })
    List<MessageRow> findMessages(@Param("id") long id);

    /** 截取最新的消息，再按原来的对话顺序返回。 */
    @Select("""
            select role, content from (
                select id, role, content from messages
                where conversation_id = #{id} order by id desc limit #{limit}
            ) recent_messages order by id
            """)
    @ConstructorArgs({
            @Arg(column = "role", javaType = String.class),
            @Arg(column = "content", javaType = String.class)
    })
    List<MessageText> findRecentMessages(@Param("id") long id, @Param("limit") int limit);

    @Insert("""
            insert into messages(conversation_id, role, content, sources)
            values(#{id}, #{role}, #{content}, #{sources})
            """)
    void insertMessage(@Param("id") long id,
                       @Param("role") String role,
                       @Param("content") String content,
                       @Param("sources") String sources);

    /** 只有会话仍使用指定标题时，才替换该标题。 */
    @Update("update conversations set title = #{newTitle} where id = #{id} and title = #{oldTitle}")
    void replaceTitle(@Param("id") long id,
                      @Param("oldTitle") String oldTitle,
                      @Param("newTitle") String newTitle);

    @Select("select count(*) from conversations")
    long countConversations();

    @Select("select count(*) from messages")
    long countMessages();
}
