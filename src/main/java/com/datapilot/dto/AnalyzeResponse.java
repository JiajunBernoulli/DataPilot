package com.datapilot.dto;

import com.datapilot.coverage.CoverageResult;
import com.datapilot.generator.TestCase;
import com.datapilot.parser.ParseResult;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * SQL分析响应
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalyzeResponse {

    /**
     * 解析结果
     */
    private ParseResult parseResult;

    /**
     * 生成的测试用例
     */
    private List<TestCase> testCases;

    /**
     * 覆盖度结果
     */
    private CoverageResult coverageResult;

    /**
     * 测试脚本
     */
    private String testScript;

    /**
     * 错误信息（如果有）
     */
    private String error;

    /**
     * 是否成功
     */
    private boolean success;
}
