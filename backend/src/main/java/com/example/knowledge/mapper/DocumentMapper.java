package com.example.knowledge.mapper;

import com.example.knowledge.mapper.typehandler.IsoTimestampTypeHandler;
import com.example.knowledge.pojo.DocumentChunk;
import com.example.knowledge.pojo.DocumentEntry;
import com.example.knowledge.pojo.DocumentSummary;
import org.apache.ibatis.annotations.Arg;
import org.apache.ibatis.annotations.ConstructorArgs;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.ResultMap;
import org.apache.ibatis.annotations.Results;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface DocumentMapper {

    String DOCUMENT_SUMMARY = """
            select d.id, d.name, d.size, d.created_at, count(c.id) as chunk_count
            from documents d left join chunks c on c.document_id = d.id
            """;
    String GROUP_BY_DOCUMENT = " group by d.id, d.name, d.size, d.created_at";

    /** 查询资料列表，同时统计每份资料的片段数。 */
    @Select(DOCUMENT_SUMMARY + GROUP_BY_DOCUMENT + " order by d.id desc")
    @Results(id = "documentSummary")
    @ConstructorArgs({
            @Arg(column = "id", javaType = long.class, id = true),
            @Arg(column = "name", javaType = String.class),
            @Arg(column = "size", javaType = long.class),
            @Arg(column = "chunk_count", javaType = int.class),
            @Arg(column = "created_at", javaType = String.class, typeHandler = IsoTimestampTypeHandler.class)
    })
    List<DocumentSummary> findAll();

    @Select(DOCUMENT_SUMMARY + " where d.id = #{id}" + GROUP_BY_DOCUMENT)
    @ResultMap("documentSummary")
    DocumentSummary findById(@Param("id") long id);

    /** 回填数据库生成的资料 ID，供片段插入时关联。 */
    @Insert("insert into documents(name, size) values(#{name}, #{size})")
    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    int insert(DocumentEntry document);

    @Insert("insert into chunks(document_id, chunk_no, content) values(#{documentId}, #{number}, #{content})")
    void insertChunk(@Param("documentId") long documentId,
                     @Param("number") int number,
                     @Param("content") String content);

    /** 资料删除后，数据库外键会级联删除下属片段。 */
    @Delete("delete from documents where id = #{id}")
    boolean delete(@Param("id") long id);

    @Select("""
            select d.id, d.name, c.chunk_no, c.content
            from chunks c join documents d on c.document_id = d.id
            """)
    @ConstructorArgs({
            @Arg(column = "id", javaType = long.class),
            @Arg(column = "name", javaType = String.class),
            @Arg(column = "chunk_no", javaType = int.class),
            @Arg(column = "content", javaType = String.class)
    })
    List<DocumentChunk> findAllChunks();

    @Select("select count(*) from documents")
    long countDocuments();

    @Select("select count(*) from chunks")
    long countChunks();
}
