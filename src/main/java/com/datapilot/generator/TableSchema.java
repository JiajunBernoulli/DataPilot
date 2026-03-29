package com.datapilot.generator;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * 表结构定义
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TableSchema {

    /**
     * 表名
     */
    private String tableName;

    /**
     * 表别名（如果有）
     */
    private String alias;

    /**
     * 列定义列表
     */
    @Builder.Default
    private List<ColumnSchema> columns = new ArrayList<>();

    /**
     * 列结构定义
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ColumnSchema {
        /**
         * 列名
         */
        private String columnName;

        /**
         * 数据类型
         */
        private DataType dataType;

        /**
         * 列别名（如果有）
         */
        private String alias;

        /**
         * 是否是主键
         */
        private boolean primaryKey;

        /**
         * 默认值
         */
        private String defaultValue;

        /**
         * 列注释
         */
        private String comment;
    }
}
