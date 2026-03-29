package com.datapilot.coverage;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * 覆盖节点
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CoverageNode {

    /**
     * 节点唯一ID
     */
    private String id;

    /**
     * 节点类型（如SqlSelect, SqlIdentifier等）
     */
    private String type;

    /**
     * 节点文本内容
     */
    private String text;

    /**
     * 节点在SQL中的起始位置
     */
    private int startPosition;

    /**
     * 节点在SQL中的结束位置
     */
    private int endPosition;

    /**
     * 父节点ID
     */
    private String parentId;

    /**
     * 子节点ID列表
     */
    @Builder.Default
    private List<String> childIds = new ArrayList<>();

    /**
     * 节点深度
     */
    private int depth;

    /**
     * 节点类别（SELECT, FROM, WHERE, JOIN等）
     */
    private String category;

    /**
     * 节点描述
     */
    private String description;
}
