package com.datapilot.parser;

import org.apache.calcite.sql.SqlNode;
import org.apache.calcite.sql.parser.SqlParseException;

/**
 * SQL方言提供者接口
 * 用户可实现此接口以支持不同的SQL方言
 */
public interface SqlDialectProvider {

    /**
     * 获取方言名称
     */
    String getDialectName();

    /**
     * 解析SQL语句，返回SqlNode树
     *
     * @param sql SQL语句
     * @return SqlNode树根节点
     * @throws SqlParseException 解析异常
     */
    SqlNode parse(String sql) throws SqlParseException;

    /**
     * 判断是否支持该SQL语句
     *
     * @param sql SQL语句
     * @return 是否支持
     */
    default boolean supports(String sql) {
        return true;
    }
}
