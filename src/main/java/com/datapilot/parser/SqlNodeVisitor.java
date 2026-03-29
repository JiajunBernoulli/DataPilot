package com.datapilot.parser;

import org.apache.calcite.sql.*;
import org.apache.calcite.sql.util.SqlBasicVisitor;
import org.apache.calcite.sql.util.SqlVisitor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * SqlNode遍历器
 * 用于提取表名、字段名等信息
 */
@Component
public class SqlNodeVisitor {

    /**
     * 提取SQL中的所有表名
     */
    public List<String> extractTableNames(SqlNode node) {
        Set<String> tableNames = new HashSet<>();

        node.accept(new SqlBasicVisitor<Void>() {
            @Override
            public Void visit(SqlIdentifier id) {
                // 表名通常是最后一个部分，且父节点是SqlBasicCall或SqlSelect等
                if (id.names.size() == 1 || id.names.size() == 2) {
                    // 可能是表名或列名，需要进一步判断
                }
                return null;
            }

            @Override
            public Void visit(SqlCall call) {
                if (call.getOperator().getKind() == SqlKind.SELECT) {
                    // 处理SELECT语句的FROM子句
                    SqlSelect select = (SqlSelect) call;
                    extractTablesFromFrom(select.getFrom(), tableNames);
                }
                // 继续遍历子节点
                for (SqlNode operand : call.getOperandList()) {
                    if (operand != null) {
                        operand.accept(this);
                    }
                }
                return null;
            }
        });

        return new ArrayList<>(tableNames);
    }

    private void extractTablesFromFrom(SqlNode from, Set<String> tableNames) {
        if (from == null) {
            return;
        }

        switch (from.getKind()) {
            case IDENTIFIER:
                // 简单表名
                SqlIdentifier id = (SqlIdentifier) from;
                tableNames.add(id.getSimple());
                break;

            case AS:
                // 带别名的表: table AS alias
                SqlBasicCall asCall = (SqlBasicCall) from;
                extractTablesFromFrom(asCall.getOperandList().get(0), tableNames);
                break;

            case JOIN:
                // JOIN语句
                SqlJoin join = (SqlJoin) from;
                extractTablesFromFrom(join.getLeft(), tableNames);
                extractTablesFromFrom(join.getRight(), tableNames);
                break;

            case SELECT:
                // 子查询
                break;

            default:
                // 其他情况，尝试提取
                if (from instanceof SqlBasicCall call) {
                    for (SqlNode operand : call.getOperandList()) {
                        extractTablesFromFrom(operand, tableNames);
                    }
                }
        }
    }

    /**
     * 提取SQL中的所有字段信息
     */
    public List<ParseResult.ColumnInfo> extractColumns(SqlNode node) {
        List<ParseResult.ColumnInfo> columns = new ArrayList<>();

        if (node.getKind() == SqlKind.SELECT) {
            SqlSelect select = (SqlSelect) node;
            SqlNodeList selectList = select.getSelectList();

            if (selectList != null) {
                for (SqlNode selectItem : selectList) {
                    columns.addAll(extractColumnsFromSelectItem(selectItem));
                }
            }
        }

        return columns;
    }

    private List<ParseResult.ColumnInfo> extractColumnsFromSelectItem(SqlNode selectItem) {
        List<ParseResult.ColumnInfo> columns = new ArrayList<>();

        switch (selectItem.getKind()) {
            case IDENTIFIER:
                SqlIdentifier id = (SqlIdentifier) selectItem;
                if (id.names.size() == 2) {
                    columns.add(ParseResult.ColumnInfo.builder()
                            .tableName(id.names.get(0))
                            .columnName(id.names.get(1))
                            .build());
                } else if (id.names.size() == 1) {
                    columns.add(ParseResult.ColumnInfo.builder()
                            .columnName(id.names.get(0))
                            .build());
                }
                break;

            case AS:
                SqlBasicCall asCall = (SqlBasicCall) selectItem;
                SqlNode expr = asCall.getOperandList().get(0);
                SqlIdentifier alias = (SqlIdentifier) asCall.getOperandList().get(1);

                List<ParseResult.ColumnInfo> baseColumns = extractColumnsFromSelectItem(expr);
                for (ParseResult.ColumnInfo col : baseColumns) {
                    col.setAlias(alias.getSimple());
                }
                columns.addAll(baseColumns);
                break;

            case ALL:
                // SELECT * 的情况
                columns.add(ParseResult.ColumnInfo.builder()
                        .columnName("*")
                        .build());
                break;

            default:
                // 表达式情况
                columns.add(ParseResult.ColumnInfo.builder()
                        .columnName(selectItem.toString())
                        .type("expression")
                        .build());
        }

        return columns;
    }

    /**
     * 获取SqlNode的所有子节点
     */
    public List<SqlNode> getChildNodes(SqlNode node) {
        List<SqlNode> children = new ArrayList<>();

        if (node instanceof SqlCall call) {
            children.addAll(call.getOperandList());
        } else if (node instanceof SqlNodeList nodeList) {
            children.addAll(nodeList);
        } else if (node instanceof SqlIdentifier id) {
            // Identifier没有子节点
        } else if (node instanceof SqlLiteral) {
            // Literal没有子节点
        }

        return children;
    }

    /**
     * 提取WHERE条件中的字段和值
     */
    public List<ConditionInfo> extractConditions(SqlNode node) {
        List<ConditionInfo> conditions = new ArrayList<>();

        if (node.getKind() == SqlKind.SELECT) {
            SqlSelect select = (SqlSelect) node;
            SqlNode where = select.getWhere();
            if (where != null) {
                extractConditionsFromWhere(where, conditions);
            }
        }

        return conditions;
    }

    private void extractConditionsFromWhere(SqlNode where, List<ConditionInfo> conditions) {
        if (where instanceof SqlBasicCall call) {
            SqlOperator op = call.getOperator();

            if (op.getKind() == SqlKind.AND || op.getKind() == SqlKind.OR) {
                // 递归处理AND/OR
                for (SqlNode operand : call.getOperandList()) {
                    extractConditionsFromWhere(operand, conditions);
                }
            } else if (op.getKind() == SqlKind.EQUALS ||
                       op.getKind() == SqlKind.NOT_EQUALS ||
                       op.getKind() == SqlKind.GREATER_THAN ||
                       op.getKind() == SqlKind.LESS_THAN ||
                       op.getKind() == SqlKind.GREATER_THAN_OR_EQUAL ||
                       op.getKind() == SqlKind.LESS_THAN_OR_EQUAL) {
                // 比较条件
                List<SqlNode> operands = call.getOperandList();
                if (operands.size() == 2) {
                    String column = extractColumnName(operands.get(0));
                    String value = extractValue(operands.get(1));
                    if (column != null) {
                        conditions.add(new ConditionInfo(column, op.getKind().name(), value));
                    }
                }
            } else if (op.getKind() == SqlKind.LIKE) {
                // LIKE条件
                List<SqlNode> operands = call.getOperandList();
                if (operands.size() == 2) {
                    String column = extractColumnName(operands.get(0));
                    String pattern = extractValue(operands.get(1));
                    if (column != null) {
                        conditions.add(new ConditionInfo(column, "LIKE", pattern));
                    }
                }
            } else if (op.getKind() == SqlKind.IN) {
                // IN条件
                List<SqlNode> operands = call.getOperandList();
                if (operands.size() >= 2) {
                    String column = extractColumnName(operands.get(0));
                    if (column != null) {
                        List<String> values = new ArrayList<>();
                        for (int i = 1; i < operands.size(); i++) {
                            String val = extractValue(operands.get(i));
                            if (val != null) {
                                values.add(val);
                            }
                        }
                        conditions.add(new ConditionInfo(column, "IN", String.join(", ", values)));
                    }
                }
            } else if (op.getKind() == SqlKind.BETWEEN) {
                // BETWEEN条件
                List<SqlNode> operands = call.getOperandList();
                if (operands.size() == 3) {
                    String column = extractColumnName(operands.get(0));
                    String low = extractValue(operands.get(1));
                    String high = extractValue(operands.get(2));
                    if (column != null) {
                        conditions.add(new ConditionInfo(column, "BETWEEN", low + " AND " + high));
                    }
                }
            }
        }
    }

    private String extractColumnName(SqlNode node) {
        if (node instanceof SqlIdentifier id) {
            return id.getSimple();
        }
        return null;
    }

    private String extractValue(SqlNode node) {
        if (node instanceof SqlLiteral literal) {
            return literal.toValue();
        } else if (node instanceof SqlIdentifier id) {
            return id.getSimple();
        }
        return node.toString();
    }

    /**
     * 条件信息
     */
    public record ConditionInfo(String column, String operator, String value) {}
}
