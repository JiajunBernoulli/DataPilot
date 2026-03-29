package com.datapilot.coverage;

import com.datapilot.generator.TestCase;
import com.datapilot.parser.ParseResult;
import com.datapilot.parser.SqlNodeVisitor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.calcite.sql.*;
import org.apache.calcite.sql.util.SqlBasicVisitor;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * SQL节点覆盖度追踪器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CoverageTracker {

    private final SqlNodeVisitor sqlNodeVisitor;

    /**
     * 从解析结果构建覆盖节点列表
     */
    public List<CoverageNode> buildCoverageNodes(ParseResult parseResult) {
        List<CoverageNode> nodes = new ArrayList<>();
        AtomicInteger counter = new AtomicInteger(0);

        buildCoverageNodesRecursive(
                parseResult.getRootNode(),
                null,
                0,
                nodes,
                counter
        );

        return nodes;
    }

    private void buildCoverageNodesRecursive(SqlNode node,
                                              String parentId,
                                              int depth,
                                              List<CoverageNode> nodes,
                                              AtomicInteger counter) {
        if (node == null) {
            return;
        }

        String nodeId = "node_" + counter.getAndIncrement();
        String type = node.getClass().getSimpleName();
        String text = node.toString();
        String category = determineCategory(node);

        List<String> childIds = new ArrayList<>();
        List<SqlNode> children = sqlNodeVisitor.getChildNodes(node);

        CoverageNode coverageNode = CoverageNode.builder()
                .id(nodeId)
                .type(type)
                .text(text.length() > 200 ? text.substring(0, 200) + "..." : text)
                .parentId(parentId)
                .childIds(childIds)
                .depth(depth)
                .category(category)
                .description(getNodeDescription(node))
                .build();

        nodes.add(coverageNode);

        // 递归处理子节点
        for (SqlNode child : children) {
            if (child != null) {
                String childId = "node_" + counter.get();
                childIds.add(childId);
                buildCoverageNodesRecursive(child, nodeId, depth + 1, nodes, counter);
            }
        }
    }

    /**
     * 确定节点的类别
     */
    private String determineCategory(SqlNode node) {
        if (node instanceof SqlSelect) return "SELECT";
        if (node instanceof SqlJoin) return "JOIN";
        if (node instanceof SqlBasicCall call) {
            SqlOperator op = call.getOperator();
            if (op.getKind() == SqlKind.AND || op.getKind() == SqlKind.OR) {
                return "LOGICAL_OPERATOR";
            }
            if (op.getKind() == SqlKind.EQUALS ||
                op.getKind() == SqlKind.NOT_EQUALS ||
                op.getKind() == SqlKind.GREATER_THAN ||
                op.getKind() == SqlKind.LESS_THAN ||
                op.getKind() == SqlKind.GREATER_THAN_OR_EQUAL ||
                op.getKind() == SqlKind.LESS_THAN_OR_EQUAL) {
                return "COMPARISON";
            }
            if (op.getKind() == SqlKind.LIKE) return "LIKE";
            if (op.getKind() == SqlKind.IN) return "IN";
            if (op.getKind() == SqlKind.BETWEEN) return "BETWEEN";
            if (op.getKind() == SqlKind.AS) return "ALIAS";
            if (op.getKind() == SqlKind.PLUS ||
                op.getKind() == SqlKind.MINUS ||
                op.getKind() == SqlKind.TIMES ||
                op.getKind() == SqlKind.DIVIDE) {
                return "ARITHMETIC";
            }
        }
        if (node instanceof SqlIdentifier) return "IDENTIFIER";
        if (node instanceof SqlLiteral) return "LITERAL";
        if (node instanceof SqlNodeList) return "LIST";
        if (node instanceof SqlOrderBy) return "ORDER_BY";
        if (node instanceof SqlWindow) return "WINDOW";
        if (node instanceof SqlWith) return "WITH";

        return "OTHER";
    }

    /**
     * 获取节点描述
     */
    private String getNodeDescription(SqlNode node) {
        if (node instanceof SqlSelect select) {
            return "SELECT query with " +
                    (select.getSelectList() != null ? select.getSelectList().size() : 0) +
                    " columns";
        }
        if (node instanceof SqlJoin join) {
            return "JOIN: " + join.getJoinType();
        }
        if (node instanceof SqlIdentifier id) {
            return "Identifier: " + id.getSimple();
        }
        if (node instanceof SqlLiteral literal) {
            return "Literal: " + literal.toValue();
        }
        if (node instanceof SqlBasicCall call) {
            return "Call: " + call.getOperator().getName();
        }
        return node.getClass().getSimpleName();
    }

    /**
     * 计算测试用例的覆盖度
     *
     * @param parseResult 解析结果
     * @param testCases   测试用例列表
     * @return 覆盖度结果
     */
    public CoverageResult calculateCoverage(ParseResult parseResult, List<TestCase> testCases) {
        List<CoverageNode> allNodes = buildCoverageNodes(parseResult);
        Set<String> coveredNodeIds = new HashSet<>();
        List<CoverageResult.NodeCoverageDetail> details = new ArrayList<>();

        // 构建节点ID到节点的映射
        Map<String, CoverageNode> nodeMap = new HashMap<>();
        for (CoverageNode node : allNodes) {
            nodeMap.put(node.getId(), node);
        }

        // 分析每个节点的覆盖情况
        for (CoverageNode node : allNodes) {
            List<String> coveredBy = new ArrayList<>();
            String reason = analyzeNodeCoverage(node, testCases, coveredBy);

            boolean covered = !coveredBy.isEmpty();

            if (covered) {
                coveredNodeIds.add(node.getId());
            }

            details.add(CoverageResult.NodeCoverageDetail.builder()
                    .nodeId(node.getId())
                    .nodeType(node.getType())
                    .nodeText(node.getText())
                    .covered(covered)
                    .coveredByTestCases(coveredBy)
                    .coverageReason(reason)
                    .build());
        }

        // 计算覆盖率
        double percentage = allNodes.isEmpty() ? 100.0 :
                (coveredNodeIds.size() * 100.0 / allNodes.size());

        return CoverageResult.builder()
                .sql(parseResult.getOriginalSql())
                .allNodes(allNodes)
                .coveredNodeIds(coveredNodeIds)
                .coveragePercentage(Math.round(percentage * 100.0) / 100.0)
                .testCaseCount(testCases.size())
                .coverageDetails(details)
                .build();
    }

    /**
     * 分析单个节点的覆盖情况
     */
    private String analyzeNodeCoverage(CoverageNode node,
                                        List<TestCase> testCases,
                                        List<String> coveredBy) {
        String category = node.getCategory();

        // SELECT类型的节点总是被覆盖（如果有测试数据）
        if ("SELECT".equals(category) || "IDENTIFIER".equals(category)) {
            if (!testCases.isEmpty()) {
                for (int i = 0; i < testCases.size(); i++) {
                    coveredBy.add("Test Case " + (i + 1));
                }
                return "覆盖: 存在测试数据";
            }
        }

        // 字面量节点 - 检查是否有测试数据匹配
        if ("LITERAL".equals(category)) {
            for (int i = 0; i < testCases.size(); i++) {
                TestCase tc = testCases.get(i);
                if (testCaseContainsValue(tc, node.getText())) {
                    coveredBy.add("Test Case " + (i + 1));
                }
            }
            if (!coveredBy.isEmpty()) {
                return "覆盖: 测试数据包含该值";
            }
            return "未覆盖: 测试数据不包含该值";
        }

        // 比较操作符 - 检查条件是否被测试
        if ("COMPARISON".equals(category) || "LIKE".equals(category) ||
            "IN".equals(category) || "BETWEEN".equals(category)) {
            for (int i = 0; i < testCases.size(); i++) {
                TestCase tc = testCases.get(i);
                if (testCaseCoversCondition(tc, node.getText())) {
                    coveredBy.add("Test Case " + (i + 1));
                }
            }
            if (!coveredBy.isEmpty()) {
                return "覆盖: 测试数据满足条件";
            }
            return "未覆盖: 测试数据不满足条件";
        }

        // 默认情况：有测试数据就算覆盖
        if (!testCases.isEmpty()) {
            for (int i = 0; i < testCases.size(); i++) {
                coveredBy.add("Test Case " + (i + 1));
            }
            return "覆盖: 存在测试数据";
        }

        return "未覆盖: 无测试数据";
    }

    /**
     * 检查测试用例是否包含某个值
     */
    private boolean testCaseContainsValue(TestCase tc, String value) {
        if (value == null) return false;

        // 清理值格式
        String cleanValue = value;
        if (value.startsWith("'") && value.endsWith("'")) {
            cleanValue = value.substring(1, value.length() - 1);
        }

        for (var tableData : tc.getTableDataMap().values()) {
            for (var row : tableData.getRows()) {
                for (var entry : row.entrySet()) {
                    Object v = entry.getValue();
                    if (v != null && v.toString().equals(cleanValue)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * 检查测试用例是否覆盖某个条件
     */
    private boolean testCaseCoversCondition(TestCase tc, String conditionText) {
        // 简化处理：检查条件中的字段是否有对应数据
        for (var cond : tc.getConditions()) {
            if (conditionText.toLowerCase().contains(cond.column().toLowerCase())) {
                return true;
            }
        }
        return false;
    }
}
