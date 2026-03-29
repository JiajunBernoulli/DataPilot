package com.datapilot.coverage;

import com.datapilot.generator.MockDataGenerator;
import com.datapilot.generator.TestCase;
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

class CoverageTrackerTest {

    private CoverageTracker coverageTracker;
    private SqlParserService sqlParserService;
    private MockDataGenerator mockDataGenerator;

    @BeforeEach
    void setUp() {
        SqlNodeVisitor sqlNodeVisitor = new SqlNodeVisitor();
        coverageTracker = new CoverageTracker(sqlNodeVisitor);
        sqlParserService = new SqlParserService(
                List.of(new StandardSqlDialectProvider()),
                sqlNodeVisitor
        );
        mockDataGenerator = new MockDataGenerator(sqlNodeVisitor);
    }

    @Test
    @DisplayName("构建覆盖节点列表")
    void testBuildCoverageNodes() throws SqlParseException {
        String sql = "SELECT id, name FROM users WHERE status = 1";
        ParseResult parseResult = sqlParserService.parse(sql);

        List<CoverageNode> nodes = coverageTracker.buildCoverageNodes(parseResult);

        assertNotNull(nodes);
        assertFalse(nodes.isEmpty());

        // 检查节点属性
        CoverageNode firstNode = nodes.get(0);
        assertNotNull(firstNode.getId());
        assertNotNull(firstNode.getType());
    }

    @Test
    @DisplayName("计算覆盖度")
    void testCalculateCoverage() throws SqlParseException {
        String sql = "SELECT id, name FROM users WHERE status = 1";
        ParseResult parseResult = sqlParserService.parse(sql);
        TestCase testCase = mockDataGenerator.generateTestCase(parseResult, 3);
        List<TestCase> testCases = List.of(testCase);

        CoverageResult result = coverageTracker.calculateCoverage(parseResult, testCases);

        assertNotNull(result);
        assertEquals(sql, result.getSql());
        assertNotNull(result.getAllNodes());
        assertNotNull(result.getCoveredNodeIds());
        assertTrue(result.getCoveragePercentage() >= 0);
        assertTrue(result.getCoveragePercentage() <= 100);
        assertEquals(1, result.getTestCaseCount());
    }

    @Test
    @DisplayName("获取覆盖统计摘要")
    void testGetCoverageSummary() throws SqlParseException {
        String sql = "SELECT id FROM users";
        ParseResult parseResult = sqlParserService.parse(sql);
        TestCase testCase = mockDataGenerator.generateTestCase(parseResult, 1);

        CoverageResult result = coverageTracker.calculateCoverage(parseResult, List.of(testCase));
        CoverageSummary summary = result.getSummary();

        assertNotNull(summary);
        assertEquals(result.getAllNodes().size(), summary.getTotalNodes());
        assertEquals(result.getCoveredNodeIds().size(), summary.getCoveredNodes());
        assertNotNull(summary.getTypeCounts());
    }

    @Test
    @DisplayName("获取未覆盖节点")
    void testGetUncoveredNodes() throws SqlParseException {
        String sql = "SELECT id, name FROM users WHERE status = 1 AND age > 18";
        ParseResult parseResult = sqlParserService.parse(sql);
        TestCase testCase = mockDataGenerator.generateTestCase(parseResult, 1);

        CoverageResult result = coverageTracker.calculateCoverage(parseResult, List.of(testCase));
        List<CoverageNode> uncovered = result.getUncoveredNodes();

        assertNotNull(uncovered);
        // 未覆盖节点不应该在coveredNodeIds中
        for (CoverageNode node : uncovered) {
            assertFalse(result.getCoveredNodeIds().contains(node.getId()));
        }
    }
}
