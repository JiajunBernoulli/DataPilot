package com.datapilot.coverage;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.*;

/**
 * 覆盖度结果
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CoverageResult {

    /**
     * SQL语句
     */
    private String sql;

    /**
     * 所有SQL节点
     */
    private List<CoverageNode> allNodes;

    /**
     * 被覆盖的节点ID集合
     */
    private Set<String> coveredNodeIds;

    /**
     * 覆盖率百分比
     */
    private double coveragePercentage;

    /**
     * 测试用例数量
     */
    private int testCaseCount;

    /**
     * 节点覆盖详情
     */
    private List<NodeCoverageDetail> coverageDetails;

    /**
     * 覆盖节点详情
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class NodeCoverageDetail {
        private String nodeId;
        private String nodeType;
        private String nodeText;
        private boolean covered;
        private List<String> coveredByTestCases; // 哪些测试用例覆盖了此节点
        private String coverageReason; // 覆盖原因
    }

    /**
     * 获取未覆盖的节点
     */
    public List<CoverageNode> getUncoveredNodes() {
        return allNodes.stream()
                .filter(node -> !coveredNodeIds.contains(node.getId()))
                .toList();
    }

    /**
     * 获取覆盖统计摘要
     */
    public CoverageSummary getSummary() {
        Map<String, Integer> typeCounts = new HashMap<>();
        Map<String, Integer> typeCovered = new HashMap<>();

        for (CoverageNode node : allNodes) {
            String type = node.getType();
            typeCounts.merge(type, 1, Integer::sum);

            if (coveredNodeIds.contains(node.getId())) {
                typeCovered.merge(type, 1, Integer::sum);
            }
        }

        return CoverageSummary.builder()
                .totalNodes(allNodes.size())
                .coveredNodes(coveredNodeIds.size())
                .uncoveredNodes(allNodes.size() - coveredNodeIds.size())
                .coveragePercentage(coveragePercentage)
                .typeCounts(typeCounts)
                .typeCovered(typeCovered)
                .build();
    }
}
