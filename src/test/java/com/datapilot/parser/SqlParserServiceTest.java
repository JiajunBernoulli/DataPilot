package com.datapilot.parser;

import org.apache.calcite.sql.parser.SqlParseException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class SqlParserServiceTest {

    private SqlParserService sqlParserService;
    private SqlNodeVisitor sqlNodeVisitor;

    @BeforeEach
    void setUp() {
        sqlNodeVisitor = new SqlNodeVisitor();
        StandardSqlDialectProvider dialectProvider = new StandardSqlDialectProvider();
        sqlParserService = new SqlParserService(List.of(dialectProvider), sqlNodeVisitor);
    }

    @Test
    @DisplayName("解析简单SELECT语句")
    void testParseSimpleSelect() throws SqlParseException {
        String sql = "SELECT id, name FROM users";

        ParseResult result = sqlParserService.parse(sql);

        assertNotNull(result);
        assertEquals(sql, result.getOriginalSql());
        assertEquals("STANDARD", result.getDialect());
        assertNotNull(result.getRootNode());
        assertNotNull(result.getSqlTreeNode());
    }

    @Test
    @DisplayName("提取表名")
    void testExtractTableNames() throws SqlParseException {
        String sql = "SELECT u.id, o.order_id FROM users u JOIN orders o ON u.id = o.user_id";

        ParseResult result = sqlParserService.parse(sql);

        List<String> tableNames = result.getTableNames();
        assertNotNull(tableNames);
        assertTrue(tableNames.contains("users"));
        assertTrue(tableNames.contains("orders"));
    }

    @Test
    @DisplayName("提取字段信息")
    void testExtractColumns() throws SqlParseException {
        String sql = "SELECT id, name, email FROM users";

        ParseResult result = sqlParserService.parse(sql);

        List<ParseResult.ColumnInfo> columns = result.getColumns();
        assertNotNull(columns);
        assertFalse(columns.isEmpty());
    }

    @Test
    @DisplayName("解析带WHERE条件的SQL")
    void testParseWithWhereClause() throws SqlParseException {
        String sql = "SELECT * FROM users WHERE status = 1 AND age > 18";

        ParseResult result = sqlParserService.parse(sql);

        assertNotNull(result);
        assertNotNull(result.getRootNode());
    }

    @Test
    @DisplayName("解析带子查询的SQL")
    void testParseWithSubquery() throws SqlParseException {
        String sql = "SELECT * FROM (SELECT id, name FROM users) AS u WHERE u.id > 10";

        ParseResult result = sqlParserService.parse(sql);

        assertNotNull(result);
    }

    @Test
    @DisplayName("解析聚合函数")
    void testParseWithAggregate() throws SqlParseException {
        String sql = "SELECT COUNT(*), AVG(amount), MAX(price) FROM orders GROUP BY status";

        ParseResult result = sqlParserService.parse(sql);

        assertNotNull(result);
    }

    @Test
    @DisplayName("无效SQL抛出异常")
    void testInvalidSql() {
        String invalidSql = "SELECT SELECT FROM FROM"; // 明显语法错误

        assertThrows(SqlParseException.class, () -> {
            sqlParserService.parse(invalidSql);
        });
    }

    @Test
    @DisplayName("获取支持的方言列表")
    void testGetSupportedDialects() {
        var dialects = sqlParserService.getSupportedDialects();

        assertNotNull(dialects);
        assertTrue(dialects.containsKey("STANDARD"));
    }
}
