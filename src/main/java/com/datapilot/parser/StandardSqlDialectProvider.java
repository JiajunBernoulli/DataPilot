package com.datapilot.parser;

import org.apache.calcite.config.Lex;
import org.apache.calcite.sql.SqlNode;
import org.apache.calcite.sql.parser.SqlParseException;
import org.apache.calcite.sql.parser.SqlParser;
import org.springframework.stereotype.Component;

/**
 * 标准SQL方言提供者
 * 使用Calcite默认的标准SQL解析
 */
@Component
public class StandardSqlDialectProvider implements SqlDialectProvider {

    @Override
    public String getDialectName() {
        return "STANDARD";
    }

    @Override
    public SqlNode parse(String sql) throws SqlParseException {
        SqlParser.Config config = SqlParser.config()
                .withLex(Lex.JAVA); // 使用Java风格的词法分析

        SqlParser parser = SqlParser.create(sql, config);
        return parser.parseQuery();
    }
}
