package com.datapilot.generator;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * 表数据
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TableData {

    /**
     * 表名
     */
    private String tableName;

    /**
     * 列名列表
     */
    private List<String> columns;

    /**
     * 数据行（每行是一个列名->值的映射）
     */
    private List<Map<String, Object>> rows;

    /**
     * 生成INSERT语句
     */
    public String toInsertStatements() {
        StringBuilder sb = new StringBuilder();

        for (Map<String, Object> row : rows) {
            sb.append("INSERT INTO ").append(tableName).append(" (");

            // 列名
            sb.append(String.join(", ", columns));
            sb.append(") VALUES (");

            // 值
            String[] values = columns.stream()
                    .map(col -> formatValue(row.get(col)))
                    .toArray(String[]::new);

            sb.append(String.join(", ", values));
            sb.append(");\n");
        }

        return sb.toString();
    }

    private String formatValue(Object value) {
        if (value == null) {
            return "NULL";
        }
        if (value instanceof Number) {
            return value.toString();
        }
        if (value instanceof Boolean) {
            return (Boolean) value ? "TRUE" : "FALSE";
        }
        // 字符串类型，加引号并转义
        return "'" + value.toString().replace("'", "''") + "'";
    }
}
