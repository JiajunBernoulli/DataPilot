# DataPilot - Developer Guide

This document provides technical details for developers and AI agents working on the DataPilot codebase.

## Project Overview

DataPilot is a SQL test case generator and coverage visualizer. It uses Apache Calcite to parse SQL into an Abstract Syntax Tree (AST), extracts metadata (tables, columns, conditions), generates intelligent mock data, and tracks SQL node coverage.

## Core Workflow

```
SQL Input
    ↓
┌─────────────────────────────────────────────────────────────┐
│  SqlParserService.parse()                                   │
│  - Uses Calcite to parse SQL into SqlNode tree              │
│  - Delegates to SqlDialectProvider for dialect-specific     │
│    parsing                                                   │
└─────────────────────────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────────────────────────┐
│  SqlNodeVisitor                                             │
│  - extractTableNames(): Traverses FROM clause               │
│  - extractColumns(): Extracts SELECT list columns           │
│  - extractConditions(): Extracts WHERE conditions           │
└─────────────────────────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────────────────────────┐
│  MockDataGenerator.generateTestCase()                       │
│  - Infers data types from column names                      │
│  - Generates realistic mock values                          │
│  - Creates INSERT statements                                │
└─────────────────────────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────────────────────────┐
│  CoverageTracker.calculateCoverage()                        │
│  - Builds coverage nodes from SqlNode tree                  │
│  - Analyzes which nodes are covered by test data            │
│  - Returns coverage percentage and details                  │
└─────────────────────────────────────────────────────────────┘
    ↓
JSON Response / Web UI
```

## Key Classes

### Parser Module (`com.datapilot.parser`)

| Class | Responsibility |
|-------|---------------|
| `SqlDialectProvider` | Interface for SQL dialect implementations. Implement this to add new dialects. |
| `StandardSqlDialectProvider` | Default implementation using standard SQL (Calcite's Java lex). |
| `SqlParserService` | Main entry point for SQL parsing. Resolves dialect and coordinates parsing. |
| `SqlNodeVisitor` | Visitor pattern implementation for traversing SqlNode trees. |
| `ParseResult` | DTO containing parsed SQL metadata. Note: `rootNode` is `@JsonIgnore` to prevent serialization issues. |

### Generator Module (`com.datapilot.generator`)

| Class | Responsibility |
|-------|---------------|
| `DataType` | Data type definition with inference logic based on column naming patterns. |
| `TableSchema` | Represents table structure with columns. |
| `MockDataGenerator` | Generates test data based on SQL metadata and column name patterns. |
| `TableData` | Container for generated table data with `toInsertStatements()` method. |
| `TestCase` | Complete test case containing table data and conditions. |

### Coverage Module (`com.datapilot.coverage`)

| Class | Responsibility |
|-------|---------------|
| `CoverageTracker` | Builds coverage nodes and calculates coverage percentage. |
| `CoverageNode` | Represents a single SQL node in the coverage tree. |
| `CoverageResult` | Complete coverage analysis result with statistics. |
| `CoverageSummary` | Aggregated coverage statistics by node type. |

## Design Patterns

### Strategy Pattern (SQL Dialects)
```java
public interface SqlDialectProvider {
    String getDialectName();
    SqlNode parse(String sql) throws SqlParseException;
}
```
New dialects can be added by implementing this interface and registering as a Spring bean.

### Visitor Pattern (SqlNode Traversal)
```java
// SqlNodeVisitor uses SqlBasicVisitor internally
node.accept(new SqlBasicVisitor<Void>() {
    @Override
    public Void visit(SqlCall call) { ... }
});
```

### Builder Pattern (DTOs)
All DTOs use Lombok's `@Builder` for fluent construction:
```java
ParseResult result = ParseResult.builder()
    .originalSql(sql)
    .tableNames(tables)
    .build();
```

## Language Guidelines

All code, documentation, and commit messages should be written in English by default. Use Chinese only when the content is inherently Chinese, such as:

- Test data that is intentionally Chinese (e.g., user names, addresses in Chinese)
- User-provided input that contains Chinese characters
- Database content or SQL samples that include Chinese data

This applies to:
- Source code and comments
- README and documentation files (like this file)
- Git commit messages
- API documentation and comments

## Commit Message Convention

All commit messages must use the following prefixes:

- `feat:` - New features or functionality
- `fix:` - Bug fixes
- `refactor:` - Code refactoring (no functional changes)
- `docs:` - Documentation changes
- `test:` - Adding or updating tests
- `chore:` - Maintenance tasks, dependencies, build changes

Format:
```
<prefix>: <简短描述>

<可选的详细说明>
```

Examples:
```
feat: add PostgreSQL dialect support
fix: resolve column extraction for aliased tables
refactor: simplify coverage calculation logic
```

## Important Notes

### SqlNode Serialization
`SqlNode` and related Calcite classes contain non-serializable fields (lambdas, internal state). Always use `@JsonIgnore` on fields that hold SqlNode objects:

```java
@JsonIgnore
private SqlNode rootNode;
```

The `sqlTreeNode` field provides a serializable tree structure for the frontend.

### Column Extraction Limitations
When SELECT uses table aliases (e.g., `SELECT u.id FROM users u`), the column extraction may not capture table context correctly. The `SqlNodeVisitor.extractColumns()` method handles common cases but may need enhancement for complex queries.

### Coverage Analysis
The current coverage analysis is heuristic-based:
- `SELECT` and `IDENTIFIER` nodes are marked covered if test data exists
- `LITERAL` nodes check if the value appears in test data
- `COMPARISON` nodes check if the condition column has data

This can be enhanced with more sophisticated analysis.

## Testing

Run tests with:
```bash
mvn test
```

Test classes are located in `src/test/java/com/datapilot/`:
- `SqlParserServiceTest` - Parser unit tests
- `MockDataGeneratorTest` - Data generation tests
- `CoverageTrackerTest` - Coverage tracking tests

## Configuration

Application configuration in `src/main/resources/application.yml`:

```yaml
server:
  port: 9527  # Custom port to avoid conflicts

spring:
  thymeleaf:
    cache: false  # Disable cache for development

logging:
  level:
    com.datapilot: DEBUG
```

## Extending the System

### Adding a New SQL Dialect

1. Create a new class implementing `SqlDialectProvider`:
```java
@Component
public class PostgresDialectProvider implements SqlDialectProvider {
    @Override
    public String getDialectName() {
        return "POSTGRESQL";
    }
    
    @Override
    public SqlNode parse(String sql) throws SqlParseException {
        // Use PostgreSQL-specific parsing
    }
}
```

2. Spring will auto-detect the bean via `@Component`.

### Adding New Data Type Inference Rules

Extend `DataType.inferFromColumnName()`:
```java
if (lowerName.contains("uuid") || lowerName.endsWith("_uuid")) {
    return DataType.builder()
        .baseType(BaseType.VARCHAR)
        .maxLength(36)
        .build();
}
```

### Enhancing Coverage Analysis

Modify `CoverageTracker.analyzeNodeCoverage()` to implement more sophisticated coverage detection logic.

## API Reference

### POST /api/analyze

Request:
```json
{
  "sql": "string (required)",
  "dialect": "string (optional, default: STANDARD)",
  "rowCount": "int (optional, default: 5)",
  "testCaseCount": "int (optional, default: 1)"
}
```

Response:
```json
{
  "success": "boolean",
  "parseResult": { "originalSql", "tableNames", "columns", "sqlTreeNode" },
  "testCases": [{ "tableDataMap", "conditions" }],
  "coverageResult": { "coveragePercentage", "allNodes", "coveredNodeIds" },
  "testScript": "string (INSERT statements)",
  "error": "string (if failed)"
}
```

### GET /api/dialects

Response:
```json
{
  "STANDARD": "com.datapilot.parser.StandardSqlDialectProvider"
}
```

### POST /api/parse

Returns only the `ParseResult` without generating test data.
