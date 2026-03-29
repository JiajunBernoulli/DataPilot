package com.datapilot.generator;

import com.datapilot.parser.ParseResult;
import com.datapilot.parser.SqlNodeVisitor;
import com.datapilot.parser.SqlParserService;
import com.datapilot.parser.StandardSqlDialectProvider;
import org.apache.calcite.sql.parser.SqlParseException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MockDataGeneratorTest {

    private MockDataGenerator mockDataGenerator;
    private SqlParserService sqlParserService;

    @BeforeEach
    void setUp() {
        SqlNodeVisitor sqlNodeVisitor = new SqlNodeVisitor();
        mockDataGenerator = new MockDataGenerator(sqlNodeVisitor);
        sqlParserService = new SqlParserService(
                List.of(new StandardSqlDialectProvider()),
                sqlNodeVisitor
        );
    }

    @Test
    @DisplayName("生成简单查询的测试数据")
    void testGenerateSimpleTestCase() throws SqlParseException {
        String sql = "SELECT id, name, email FROM users WHERE status = 1";
        ParseResult parseResult = sqlParserService.parse(sql);

        TestCase testCase = mockDataGenerator.generateTestCase(parseResult, 3);

        assertNotNull(testCase);
        assertEquals(sql, testCase.getSql());
        assertNotNull(testCase.getTableDataMap());
        assertTrue(testCase.getTableDataMap().containsKey("users"));

        TableData usersData = testCase.getTableDataMap().get("users");
        assertEquals("users", usersData.getTableName());
        assertEquals(3, usersData.getRows().size());
        assertNotNull(usersData.getColumns());
    }

    @Test
    @DisplayName("生成JOIN查询的测试数据")
    void testGenerateJoinTestCase() throws SqlParseException {
        String sql = "SELECT u.id, o.order_id FROM users u JOIN orders o ON u.id = o.user_id";
        ParseResult parseResult = sqlParserService.parse(sql);

        TestCase testCase = mockDataGenerator.generateTestCase(parseResult, 2);

        assertNotNull(testCase);
        assertTrue(testCase.getTableDataMap().containsKey("users"));
        assertTrue(testCase.getTableDataMap().containsKey("orders"));
    }

    @Test
    @DisplayName("生成的数据包含正确的列")
    void testGeneratedDataColumns() throws SqlParseException {
        String sql = "SELECT id, name, email, phone FROM users";
        ParseResult parseResult = sqlParserService.parse(sql);

        TestCase testCase = mockDataGenerator.generateTestCase(parseResult, 1);

        TableData usersData = testCase.getTableDataMap().get("users");
        assertTrue(usersData.getColumns().contains("id"));

        var firstRow = usersData.getRows().get(0);
        assertNotNull(firstRow.get("id"));
    }

    @Test
    @DisplayName("生成INSERT语句")
    void testGenerateInsertStatements() throws SqlParseException {
        String sql = "SELECT id, name FROM users";
        ParseResult parseResult = sqlParserService.parse(sql);

        TestCase testCase = mockDataGenerator.generateTestCase(parseResult, 2);
        TableData usersData = testCase.getTableDataMap().get("users");

        String insertStatements = usersData.toInsertStatements();

        assertNotNull(insertStatements);
        assertTrue(insertStatements.contains("INSERT INTO users"));
        assertTrue(insertStatements.contains("VALUES"));
    }

    @Test
    @DisplayName("生成完整测试脚本")
    void testGenerateTestScript() throws SqlParseException {
        String sql = "SELECT id, name FROM users WHERE status = 1";
        ParseResult parseResult = sqlParserService.parse(sql);

        TestCase testCase = mockDataGenerator.generateTestCase(parseResult, 2);

        String script = testCase.toTestScript();

        assertNotNull(script);
        assertTrue(script.contains("-- Test Case"));
        assertTrue(script.contains("INSERT INTO"));
        assertTrue(script.contains(sql));
    }
}
