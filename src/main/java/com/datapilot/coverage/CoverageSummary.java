package com.datapilot.coverage;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 覆盖度统计摘要
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CoverageSummary {

    /**
     * 总节点数
     */
    private int totalNodes;

    /**
     * 已覆盖节点数
     */
    private int coveredNodes;

    /**
     * 未覆盖节点数
     */
    private int uncoveredNodes;

    /**
     * 覆盖率百分比
     */
    private double coveragePercentage;

    /**
     * 各类型节点数量
     */
    private Map<String, Integer> typeCounts;

    /**
     * 各类型已覆盖数量
     */
    private Map<String, Integer> typeCovered;
}