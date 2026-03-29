package com.datapilot.generator;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 数据类型定义
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DataType {

    /**
     * 基础类型枚举
     */
    public enum BaseType {
        INTEGER,
        BIGINT,
        DECIMAL,
        VARCHAR,
        CHAR,
        BOOLEAN,
        DATE,
        TIMESTAMP,
        TIME,
        DOUBLE,
        FLOAT,
        UNKNOWN
    }

    /**
     * 基础类型
     */
    private BaseType baseType;

    /**
     * 字符串最大长度（用于VARCHAR/CHAR）
     */
    private Integer maxLength;

    /**
     * 数字精度（用于DECIMAL）
     */
    private Integer precision;

    /**
     * 数字小数位数（用于DECIMAL）
     */
    private Integer scale;

    /**
     * 是否可为空
     */
    private boolean nullable;

    /**
     * 根据类型名称推断数据类型
     */
    public static DataType fromTypeName(String typeName) {
        if (typeName == null) {
            return DataType.builder().baseType(BaseType.UNKNOWN).build();
        }

        String upperName = typeName.toUpperCase();

        if (upperName.contains("INT") || upperName.equals("INTEGER")) {
            return DataType.builder().baseType(BaseType.INTEGER).nullable(true).build();
        }
        if (upperName.contains("BIGINT") || upperName.contains("LONG")) {
            return DataType.builder().baseType(BaseType.BIGINT).nullable(true).build();
        }
        if (upperName.contains("DECIMAL") || upperName.contains("NUMERIC")) {
            return DataType.builder().baseType(BaseType.DECIMAL).precision(10).scale(2).nullable(true).build();
        }
        if (upperName.contains("DOUBLE")) {
            return DataType.builder().baseType(BaseType.DOUBLE).nullable(true).build();
        }
        if (upperName.contains("FLOAT")) {
            return DataType.builder().baseType(BaseType.FLOAT).nullable(true).build();
        }
        if (upperName.contains("VARCHAR") || upperName.contains("TEXT") || upperName.contains("STRING")) {
            return DataType.builder().baseType(BaseType.VARCHAR).maxLength(255).nullable(true).build();
        }
        if (upperName.contains("CHAR")) {
            return DataType.builder().baseType(BaseType.CHAR).maxLength(1).nullable(true).build();
        }
        if (upperName.contains("BOOL")) {
            return DataType.builder().baseType(BaseType.BOOLEAN).nullable(true).build();
        }
        if (upperName.contains("TIMESTAMP") || upperName.contains("DATETIME")) {
            return DataType.builder().baseType(BaseType.TIMESTAMP).nullable(true).build();
        }
        if (upperName.contains("DATE")) {
            return DataType.builder().baseType(BaseType.DATE).nullable(true).build();
        }
        if (upperName.contains("TIME")) {
            return DataType.builder().baseType(BaseType.TIME).nullable(true).build();
        }

        return DataType.builder().baseType(BaseType.UNKNOWN).nullable(true).build();
    }

    /**
     * 根据列名推断数据类型（基于常见命名约定）
     */
    public static DataType inferFromColumnName(String columnName) {
        if (columnName == null) {
            return DataType.builder().baseType(BaseType.UNKNOWN).build();
        }

        String lowerName = columnName.toLowerCase();

        // ID类型
        if (lowerName.endsWith("_id") || lowerName.equals("id")) {
            return DataType.builder().baseType(BaseType.BIGINT).nullable(false).build();
        }

        // 名称类型
        if (lowerName.contains("name") || lowerName.endsWith("_name")) {
            return DataType.builder().baseType(BaseType.VARCHAR).maxLength(100).nullable(true).build();
        }

        // 描述、备注
        if (lowerName.contains("desc") || lowerName.contains("description") ||
            lowerName.contains("remark") || lowerName.contains("comment")) {
            return DataType.builder().baseType(BaseType.VARCHAR).maxLength(500).nullable(true).build();
        }

        // 金额、价格
        if (lowerName.contains("amount") || lowerName.contains("price") ||
            lowerName.contains("cost") || lowerName.contains("money") ||
            lowerName.contains("salary") || lowerName.contains("fee")) {
            return DataType.builder().baseType(BaseType.DECIMAL).precision(15).scale(2).nullable(true).build();
        }

        // 数量
        if (lowerName.contains("count") || lowerName.contains("qty") ||
            lowerName.contains("quantity") || lowerName.contains("num")) {
            return DataType.builder().baseType(BaseType.INTEGER).nullable(true).build();
        }

        // 比率、百分比
        if (lowerName.contains("rate") || lowerName.contains("ratio") ||
            lowerName.contains("percent")) {
            return DataType.builder().baseType(BaseType.DECIMAL).precision(5).scale(4).nullable(true).build();
        }

        // 状态、类型
        if (lowerName.contains("status") || lowerName.contains("type") ||
            lowerName.contains("flag")) {
            return DataType.builder().baseType(BaseType.INTEGER).nullable(true).build();
        }

        // 布尔类型
        if (lowerName.startsWith("is_") || lowerName.startsWith("has_") ||
            lowerName.startsWith("can_") || lowerName.startsWith("should_")) {
            return DataType.builder().baseType(BaseType.BOOLEAN).nullable(true).build();
        }

        // 日期时间
        if (lowerName.contains("time") || lowerName.endsWith("_at")) {
            return DataType.builder().baseType(BaseType.TIMESTAMP).nullable(true).build();
        }

        if (lowerName.contains("date") || lowerName.endsWith("_date")) {
            return DataType.builder().baseType(BaseType.DATE).nullable(true).build();
        }

        // 邮箱
        if (lowerName.contains("email")) {
            return DataType.builder().baseType(BaseType.VARCHAR).maxLength(100).nullable(true).build();
        }

        // 电话
        if (lowerName.contains("phone") || lowerName.contains("mobile") ||
            lowerName.contains("tel")) {
            return DataType.builder().baseType(BaseType.VARCHAR).maxLength(20).nullable(true).build();
        }

        // 地址
        if (lowerName.contains("address")) {
            return DataType.builder().baseType(BaseType.VARCHAR).maxLength(200).nullable(true).build();
        }

        // URL
        if (lowerName.contains("url") || lowerName.contains("link") ||
            lowerName.contains("website")) {
            return DataType.builder().baseType(BaseType.VARCHAR).maxLength(500).nullable(true).build();
        }

        // 默认VARCHAR
        return DataType.builder().baseType(BaseType.VARCHAR).maxLength(255).nullable(true).build();
    }
}
