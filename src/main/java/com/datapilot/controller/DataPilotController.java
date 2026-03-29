package com.datapilot.controller;

import com.datapilot.coverage.CoverageResult;
import com.datapilot.coverage.CoverageTracker;
import com.datapilot.dto.AnalyzeRequest;
import com.datapilot.dto.AnalyzeResponse;
import com.datapilot.generator.MockDataGenerator;
import com.datapilot.generator.TestCase;
import com.datapilot.parser.ParseResult;
import com.datapilot.parser.SqlParserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.calcite.sql.parser.SqlParseException;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

/**
 * DataPilot Web控制器
 */
@Slf4j
@Controller
@RequiredArgsConstructor
public class DataPilotController {

    private final SqlParserService sqlParserService;
    private final MockDataGenerator mockDataGenerator;
    private final CoverageTracker coverageTracker;

    /**
     * 首页
     */
    @GetMapping("/")
    public String index() {
        return "index";
    }

    /**
     * 分析SQL API
     */
    @PostMapping("/api/analyze")
    @ResponseBody
    public ResponseEntity<AnalyzeResponse> analyze(@RequestBody AnalyzeRequest request) {
        try {
            // 1. 解析SQL
            ParseResult parseResult = sqlParserService.parse(request.getSql(), request.getDialect());

            // 2. 生成测试用例
            List<TestCase> testCases = new ArrayList<>();
            StringBuilder allScripts = new StringBuilder();

            for (int i = 0; i < request.getTestCaseCount(); i++) {
                TestCase testCase = mockDataGenerator.generateTestCase(parseResult, request.getRowCount());
                testCases.add(testCase);
                allScripts.append("-- Test Case ").append(i + 1).append("\n");
                allScripts.append(testCase.toTestScript());
                allScripts.append("\n\n");
            }

            // 3. 计算覆盖度
            CoverageResult coverageResult = coverageTracker.calculateCoverage(parseResult, testCases);

            // 4. 构建响应
            AnalyzeResponse response = AnalyzeResponse.builder()
                    .success(true)
                    .parseResult(parseResult)
                    .testCases(testCases)
                    .coverageResult(coverageResult)
                    .testScript(allScripts.toString())
                    .build();

            return ResponseEntity.ok(response);

        } catch (SqlParseException e) {
            log.error("SQL parse error", e);
            return ResponseEntity.ok(AnalyzeResponse.builder()
                    .success(false)
                    .error("SQL解析错误: " + e.getMessage())
                    .build());
        } catch (Exception e) {
            log.error("Analysis error", e);
            return ResponseEntity.ok(AnalyzeResponse.builder()
                    .success(false)
                    .error("分析错误: " + e.getMessage())
                    .build());
        }
    }

    /**
     * 获取支持的SQL方言列表
     */
    @GetMapping("/api/dialects")
    @ResponseBody
    public ResponseEntity<?> getDialects() {
        return ResponseEntity.ok(sqlParserService.getSupportedDialects());
    }

    /**
     * 获取SQL树节点（用于可视化）
     */
    @PostMapping("/api/parse")
    @ResponseBody
    public ResponseEntity<?> parseSql(@RequestBody AnalyzeRequest request) {
        try {
            ParseResult result = sqlParserService.parse(request.getSql(), request.getDialect());
            return ResponseEntity.ok(result);
        } catch (SqlParseException e) {
            return ResponseEntity.badRequest().body("SQL解析错误: " + e.getMessage());
        }
    }
}
