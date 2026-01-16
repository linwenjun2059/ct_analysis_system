package com.hadoop.consumer.hbase;

/**
 * HBase数据访问对象接口
 */
public interface HBaseDAO {
    
    /**
     * 初始化表结构
     * @param namespace 命名空间
     * @param tableName 表名
     * @param columnFamilies 列族数组
     * @throws Exception
     */
    void initNamespaceAndTable(String namespace, String tableName, String... columnFamilies) throws Exception;
    
    /**
     * 向HBase表中插入数据
     * @param namespace 命名空间
     * @param tableName 表名
     * @param rowKey 行键
     * @param columnFamily 列族
     * @param column 列
     * @param value 值
     * @throws Exception
     */
    void insertData(String namespace, String tableName, String rowKey, String columnFamily, String column, String value) throws Exception;
    
    /**
     * 关闭资源
     * @throws Exception
     */
    void close() throws Exception;
}



