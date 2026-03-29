package com.datapilot.generator;

import com.datapilot.parser.ParseResult;
import com.datapilot.parser.SqlNodeVisitor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.calcite.sql.SqlNode;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Mock数据生成器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MockDataGenerator {

    private final SqlNodeVisitor sqlNodeVisitor;

    private static final Random RANDOM = new Random();

    /**
     * 生成测试用例
     *
     * @param parseResult SQL解析结果
     * @param rowCount    每个表生成的行数
     * @return 测试用例
     */
    public TestCase generateTestCase(ParseResult parseResult, int rowCount) {
        // 从SQL提取条件
        List<SqlNodeVisitor.ConditionInfo> conditions = sqlNodeVisitor.extractConditions(parseResult.getRootNode());

        // 生成表数据
        Map<String, TableData> tableDataMap = new LinkedHashMap<>();

        for (String tableName : parseResult.getTableNames()) {
            TableSchema schema = inferTableSchema(tableName, parseResult.getColumns(), conditions);
            TableData tableData = generateTableData(schema, rowCount);
            tableDataMap.put(tableName, tableData);
        }

        return TestCase.builder()
                .sql(parseResult.getOriginalSql())
                .tableDataMap(tableDataMap)
                .conditions(conditions)
                .build();
    }

    /**
     * 推断表结构
     */
    private TableSchema inferTableSchema(String tableName,
                                          List<ParseResult.ColumnInfo> columns,
                                          List<SqlNodeVisitor.ConditionInfo> conditions) {
        TableSchema.TableSchemaBuilder builder = TableSchema.builder()
                .tableName(tableName);

        List<TableSchema.ColumnSchema> columnSchemas = new ArrayList<>();

        // 从SELECT列表中提取列
        for (ParseResult.ColumnInfo col : columns) {
            if (tableName.equals(col.getTableName()) || col.getTableName() == null) {
                DataType dataType = DataType.inferFromColumnName(col.getColumnName());

                // 根据条件推断可能的值
                String defaultValue = inferValueFromConditions(col.getColumnName(), conditions, dataType);

                columnSchemas.add(TableSchema.ColumnSchema.builder()
                        .columnName(col.getColumnName())
                        .dataType(dataType)
                        .alias(col.getAlias())
                        .defaultValue(defaultValue)
                        .build());
            }
        }

        // 如果没有明确的列，根据条件推断
        if (columnSchemas.isEmpty()) {
            for (SqlNodeVisitor.ConditionInfo cond : conditions) {
                DataType dataType = DataType.inferFromColumnName(cond.column());
                columnSchemas.add(TableSchema.ColumnSchema.builder()
                        .columnName(cond.column())
                        .dataType(dataType)
                        .build());
            }
        }

        // 确保至少有ID列
        boolean hasId = columnSchemas.stream()
                .anyMatch(c -> "id".equalsIgnoreCase(c.getColumnName()));
        if (!hasId) {
            columnSchemas.add(0, TableSchema.ColumnSchema.builder()
                    .columnName("id")
                    .dataType(DataType.builder().baseType(DataType.BaseType.BIGINT).build())
                    .primaryKey(true)
                    .build());
        }

        builder.columns(columnSchemas);
        return builder.build();
    }

    /**
     * 从条件推断列的可能值
     */
    private String inferValueFromConditions(String columnName,
                                             List<SqlNodeVisitor.ConditionInfo> conditions,
                                             DataType dataType) {
        for (SqlNodeVisitor.ConditionInfo cond : conditions) {
            if (columnName.equalsIgnoreCase(cond.column())) {
                return cond.value();
            }
        }
        return null;
    }

    /**
     * 生成表数据
     */
    private TableData generateTableData(TableSchema schema, int rowCount) {
        List<Map<String, Object>> rows = new ArrayList<>();

        for (int i = 0; i < rowCount; i++) {
            Map<String, Object> row = new LinkedHashMap<>();

            for (TableSchema.ColumnSchema column : schema.getColumns()) {
                Object value = generateValue(column, i);
                row.put(column.getColumnName(), value);
            }

            rows.add(row);
        }

        return TableData.builder()
                .tableName(schema.getTableName())
                .columns(schema.getColumns().stream()
                        .map(TableSchema.ColumnSchema::getColumnName)
                        .toList())
                .rows(rows)
                .build();
    }

    /**
     * 生成单个值
     */
    private Object generateValue(TableSchema.ColumnSchema column, int rowIndex) {
        // 如果有默认值且是第一行，使用默认值
        if (column.getDefaultValue() != null && rowIndex == 0) {
            return parseValue(column.getDefaultValue(), column.getDataType());
        }

        DataType dataType = column.getDataType();
        String columnName = column.getColumnName().toLowerCase();

        // 根据列名生成更智能的Mock数据
        Object smartValue = generateSmartValue(columnName, dataType, rowIndex);
        if (smartValue != null) {
            return smartValue;
        }

        // 根据数据类型生成
        return generateValueByType(dataType, rowIndex);
    }

    /**
     * 根据列名生成智能Mock数据
     */
    private Object generateSmartValue(String columnName, DataType dataType, int rowIndex) {
        // 名称
        if (columnName.contains("name") && !columnName.contains("user")) {
            return generateName(columnName, rowIndex);
        }

        // 用户名
        if (columnName.contains("user") && columnName.contains("name")) {
            return "user_" + (rowIndex + 1);
        }

        // 邮箱
        if (columnName.contains("email")) {
            return "user" + (rowIndex + 1) + "@example.com";
        }

        // 电话
        if (columnName.contains("phone") || columnName.contains("mobile") || columnName.contains("tel")) {
            return generatePhone();
        }

        // 地址
        if (columnName.contains("address")) {
            return generateAddress(rowIndex);
        }

        // 布尔类型
        if (dataType.getBaseType() == DataType.BaseType.BOOLEAN ||
            columnName.startsWith("is_") || columnName.startsWith("has_")) {
            return RANDOM.nextBoolean();
        }

        // 状态
        if (columnName.contains("status")) {
            return RANDOM.nextInt(4); // 0-3
        }

        // 类型
        if (columnName.equals("type") || columnName.endsWith("_type")) {
            return RANDOM.nextInt(5) + 1; // 1-5
        }

        // 日期
        if (columnName.contains("date") && !columnName.contains("update") && !columnName.contains("create")) {
            return generateDate();
        }

        // 创建时间、更新时间
        if (columnName.contains("create") || columnName.contains("update") ||
            columnName.endsWith("_at")) {
            return generateTimestamp();
        }

        return null;
    }

    /**
     * 根据数据类型生成值
     */
    private Object generateValueByType(DataType dataType, int rowIndex) {
        switch (dataType.getBaseType()) {
            case INTEGER:
                return RANDOM.nextInt(1000);
            case BIGINT:
                return (long) (rowIndex + 1);
            case DECIMAL:
                return BigDecimal.valueOf(RANDOM.nextDouble() * 10000)
                        .setScale(dataType.getScale() != null ? dataType.getScale() : 2,
                                java.math.RoundingMode.HALF_UP);
            case DOUBLE:
            case FLOAT:
                return RANDOM.nextDouble() * 1000;
            case VARCHAR:
            case CHAR:
                int length = dataType.getMaxLength() != null ? Math.min(dataType.getMaxLength(), 50) : 20;
                return generateRandomString(length);
            case BOOLEAN:
                return RANDOM.nextBoolean();
            case DATE:
                return generateDate();
            case TIMESTAMP:
                return generateTimestamp();
            case TIME:
                return generateTime();
            default:
                return "value_" + rowIndex;
        }
    }

    private String generateName(String columnName, int index) {
        String[] firstNames = {"张", "李", "王", "刘", "陈", "杨", "赵", "黄", "周", "吴"};
        String[] lastNames = {"伟", "芳", "娜", "敏", "静", "丽", "强", "磊", "军", "洋"};
        String[] products = {"商品A", "商品B", "商品C", "商品D", "商品E"};
        String[] companies = {"公司A", "公司B", "公司C", "公司D", "公司E"};

        if (columnName.contains("product") || columnName.contains("goods")) {
            return products[index % products.length];
        }
        if (columnName.contains("company") || columnName.contains("supplier")) {
            return companies[index % companies.length];
        }

        return firstNames[index % firstNames.length] + lastNames[RANDOM.nextInt(lastNames.length)];
    }

    private String generatePhone() {
        String[] prefixes = {"138", "139", "186", "187", "150", "151", "177", "188"};
        StringBuilder sb = new StringBuilder(prefixes[RANDOM.nextInt(prefixes.length)]);
        for (int i = 0; i < 8; i++) {
            sb.append(RANDOM.nextInt(10));
        }
        return sb.toString();
    }

    private String generateAddress(int index) {
        String[] cities = {"北京市朝阳区", "上海市浦东新区", "广州市天河区", "深圳市南山区", "杭州市西湖区"};
        return cities[index % cities.length] + "某某路" + (RANDOM.nextInt(999) + 1) + "号";
    }

    private String generateDate() {
        LocalDate date = LocalDate.now().minusDays(RANDOM.nextInt(365));
        return date.format(DateTimeFormatter.ISO_LOCAL_DATE);
    }

    private String generateTimestamp() {
        LocalDateTime dateTime = LocalDateTime.now()
                .minusDays(RANDOM.nextInt(365))
                .minusHours(RANDOM.nextInt(24));
        return dateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    private String generateTime() {
        LocalTime time = LocalTime.of(RANDOM.nextInt(24), RANDOM.nextInt(60), RANDOM.nextInt(60));
        return time.format(DateTimeFormatter.ofPattern("HH:mm:ss"));
    }

    private String generateRandomString(int maxLength) {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder sb = new StringBuilder();
        int length = Math.max(1, RANDOM.nextInt(maxLength));
        for (int i = 0; i < length; i++) {
            sb.append(chars.charAt(RANDOM.nextInt(chars.length())));
        }
        return sb.toString();
    }

    private Object parseValue(String value, DataType dataType) {
        if (value == null || value.isEmpty()) {
            return null;
        }

        try {
            switch (dataType.getBaseType()) {
                case INTEGER:
                    return Integer.parseInt(value);
                case BIGINT:
                    return Long.parseLong(value);
                case DECIMAL:
                    return new BigDecimal(value);
                case DOUBLE:
                case FLOAT:
                    return Double.parseDouble(value);
                case BOOLEAN:
                    return Boolean.parseBoolean(value);
                default:
                    // 移除引号
                    if (value.startsWith("'") && value.endsWith("'")) {
                        return value.substring(1, value.length() - 1);
                    }
                    return value;
            }
        } catch (NumberFormatException e) {
            return value;
        }
    }
}
