package com.datapilot.parser;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.calcite.sql.SqlNode;

import java.util.List;

/**
 * SQL解析结果
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParseResult {

    /**
     * 原始SQL语句
     */
    private String originalSql;

    /**
     * SqlNode树根节点（不序列化，仅内部使用）
     */
    @JsonIgnore
    private SqlNode rootNode;

    /**
     * 解析使用的方言
     */
    private String dialect;

    /**
     * 提取的表名列表
     */
    private List<String> tableNames;

    /**
     * 提取的字段列表
     */
    private List<ColumnInfo> columns;

    /**
     * SQL节点树结构（用于前端展示）
     */
    private SqlTreeNode sqlTreeNode;

    /**
     * 字段信息
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ColumnInfo {
        private String tableName;
        private String columnName;
        private String alias;
        private String type;
    }

    /**
     * SQL树节点结构（用于前端JSON序列化）
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SqlTreeNode {
        private String id;
        private String type;
        private String text;
        private List<SqlTreeNode> children;
    }
}
