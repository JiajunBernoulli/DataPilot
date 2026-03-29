package com.datapilot.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * SQL分析请求
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalyzeRequest {

    /**
     * SQL语句
     */
    private String sql;

    /**
     * 方言（可选）
     */
    private String dialect;

    /**
     * 每个表生成的测试数据行数
     */
    @Builder.Default
    private int rowCount = 5;

    /**
     * 测试用例数量
     */
    @Builder.Default
    private int testCaseCount = 1;
}
