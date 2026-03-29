package com.datapilot.parser;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.calcite.sql.SqlNode;
import org.apache.calcite.sql.parser.SqlParseException;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * SQL解析服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SqlParserService {

    private final List<SqlDialectProvider> dialectProviders;
    private final SqlNodeVisitor sqlNodeVisitor;

    /**
     * 使用指定方言解析SQL
     *
     * @param sql        SQL语句
     * @param dialectName 方言名称（null则使用默认）
     * @return 解析结果
     */
    public ParseResult parse(String sql, String dialectName) throws SqlParseException {
        SqlDialectProvider provider = resolveProvider(dialectName);
        SqlNode rootNode = provider.parse(sql);

        // 提取表名和字段
        List<String> tableNames = sqlNodeVisitor.extractTableNames(rootNode);
        List<ParseResult.ColumnInfo> columns = sqlNodeVisitor.extractColumns(rootNode);

        // 构建SQL树结构
        ParseResult.SqlTreeNode sqlTreeNode = buildSqlTreeNode(rootNode);

        return ParseResult.builder()
                .originalSql(sql)
                .rootNode(rootNode)
                .dialect(provider.getDialectName())
                .tableNames(tableNames)
                .columns(columns)
                .sqlTreeNode(sqlTreeNode)
                .build();
    }

    /**
     * 使用默认方言解析SQL
     */
    public ParseResult parse(String sql) throws SqlParseException {
        return parse(sql, null);
    }

    /**
     * 获取所有支持的方言
     */
    public Map<String, String> getSupportedDialects() {
        Map<String, String> dialects = new HashMap<>();
        for (SqlDialectProvider provider : dialectProviders) {
            dialects.put(provider.getDialectName(), provider.getClass().getName());
        }
        return dialects;
    }

    private SqlDialectProvider resolveProvider(String dialectName) {
        if (dialectName == null || dialectName.isEmpty()) {
            return dialectProviders.stream()
                    .filter(p -> "STANDARD".equals(p.getDialectName()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("No default SQL dialect provider found"));
        }

        return dialectProviders.stream()
                .filter(p -> dialectName.equalsIgnoreCase(p.getDialectName()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown dialect: " + dialectName));
    }

    private ParseResult.SqlTreeNode buildSqlTreeNode(SqlNode node) {
        return buildSqlTreeNode(node, UUID.randomUUID().toString());
    }

    private ParseResult.SqlTreeNode buildSqlTreeNode(SqlNode node, String id) {
        if (node == null) {
            return null;
        }

        String type = node.getClass().getSimpleName();
        String text = node.toString();

        List<ParseResult.SqlTreeNode> childNodes = sqlNodeVisitor.getChildNodes(node)
                .stream()
                .map(child -> buildSqlTreeNode(child, UUID.randomUUID().toString()))
                .toList();

        return ParseResult.SqlTreeNode.builder()
                .id(id)
                .type(type)
                .text(text)
                .children(childNodes)
                .build();
    }
}
