package com.example.knowledge.mapper.typehandler;

import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;

/** 将数据库时间映射为接口使用的 UTC 时间字符串。 */
public class IsoTimestampTypeHandler extends BaseTypeHandler<String> {

    @Override
    public void setNonNullParameter(PreparedStatement statement, int index, String value, JdbcType jdbcType)
            throws SQLException {
        statement.setTimestamp(index, Timestamp.from(Instant.parse(value)));
    }

    @Override
    public String getNullableResult(ResultSet resultSet, String columnName) throws SQLException {
        return format(resultSet.getTimestamp(columnName));
    }

    @Override
    public String getNullableResult(ResultSet resultSet, int columnIndex) throws SQLException {
        return format(resultSet.getTimestamp(columnIndex));
    }

    @Override
    public String getNullableResult(CallableStatement statement, int columnIndex) throws SQLException {
        return format(statement.getTimestamp(columnIndex));
    }

    private String format(Timestamp value) {
        return value == null ? null : value.toInstant().toString();
    }
}
