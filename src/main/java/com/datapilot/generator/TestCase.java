package com.datapilot.generator;

import com.datapilot.parser.SqlNodeVisitor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * 测试用例
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TestCase {

    /**
     * 原始SQL语句
     */
    private String sql;

    /**
     * 表数据映射（表名 -> 表数据）
     */
    private Map<String, TableData> tableDataMap;

    /**
     * 提取的条件信息
     */
    private List<SqlNodeVisitor.ConditionInfo> conditions;

    /**
     * 生成完整的测试脚本
     */
    public String toTestScript() {
        StringBuilder sb = new StringBuilder();

        sb.append("-- ============================================\n");
        sb.append("-- Test Case for SQL:\n");
        sb.append("-- ").append(sql).append("\n");
        sb.append("-- ============================================\n\n");

        sb.append("-- Test Data Setup\n");
        sb.append("-- ----------------------------------------\n\n");

        for (TableData tableData : tableDataMap.values()) {
            sb.append("-- Table: ").append(tableData.getTableName()).append("\n");
            sb.append(tableData.toInsertStatements());
            sb.append("\n");
        }

        sb.append("-- Test Query\n");
        sb.append("-- ----------------------------------------\n");
        sb.append(sql).append(";\n");

        return sb.toString();
    }
}
