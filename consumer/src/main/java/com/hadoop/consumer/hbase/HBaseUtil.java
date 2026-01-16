package com.hadoop.consumer.hbase;

import org.apache.hadoop.hbase.NamespaceDescriptor;
import org.apache.hadoop.hbase.NamespaceExistException;
import org.apache.hadoop.hbase.TableName;
import org.apache.hadoop.hbase.client.*;
import org.apache.hadoop.hbase.util.Bytes;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * HBase工具类，实现HBaseDAO接口
 * 优化版：使用BufferedMutator批量写入，提升性能
 */
public class HBaseUtil implements HBaseDAO {
    
    private Connection connection;
    private Admin admin;
    
    // 使用Map缓存BufferedMutator，避免重复创建
    private Map<String, BufferedMutator> mutatorCache = new ConcurrentHashMap<>();
    
    // 批量缓存，用于攒批
    private Map<String, List<Put>> batchCache = new ConcurrentHashMap<>();
    
    // 批量大小配置
    private static final int BATCH_SIZE = 100; // 每100条提交一次
    private static final long FLUSH_INTERVAL = 5000; // 5秒强制刷新一次
    
    // 上次刷新时间
    private Map<String, Long> lastFlushTime = new ConcurrentHashMap<>();
    
    /**
     * 构造函数，初始化连接和Admin对象
     */
    public HBaseUtil() {
        try {
            connection = ConnectionInstance.getConnection();
            admin = connection.getAdmin();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    
    /**
     * 初始化命名空间和表
     * @param namespace 命名空间
     * @param tableName 表名
     * @param columnFamilies 列族数组
     */
    @Override
    public void initNamespaceAndTable(String namespace, String tableName, String... columnFamilies) throws Exception {
        // 创建命名空间
        createNamespaceIfNotExists(namespace);
        
        // 创建表
        createTableIfNotExists(namespace, tableName, columnFamilies);
    }
    
    /**
     * 创建命名空间（如果不存在）
     * @param namespace 命名空间名称
     */
    private void createNamespaceIfNotExists(String namespace) throws IOException {
        try {
            // 创建命名空间描述符
            NamespaceDescriptor namespaceDescriptor = NamespaceDescriptor.create(namespace).build();
            // 创建命名空间
            admin.createNamespace(namespaceDescriptor);
            System.out.println("命名空间 " + namespace + " 创建成功！");
        } catch (NamespaceExistException e) {
            System.out.println("命名空间 " + namespace + " 已存在！");
        }
    }
    
    /**
     * 创建表（如果不存在）
     * @param namespace 命名空间
     * @param tableName 表名
     * @param columnFamilies 列族数组
     */
    private void createTableIfNotExists(String namespace, String tableName, String... columnFamilies) throws IOException {
        // 构建完整表名
        TableName table = TableName.valueOf(namespace + ":" + tableName);
        
        // 判断表是否存在
        if (admin.tableExists(table)) {
            System.out.println("表 " + table.getNameAsString() + " 已存在！");
            return;
        }
        
        // 创建表描述符构建器
        TableDescriptorBuilder tableDescriptorBuilder = TableDescriptorBuilder.newBuilder(table);
        
        // 添加列族
        for (String columnFamily : columnFamilies) {
            ColumnFamilyDescriptor columnFamilyDescriptor = 
                ColumnFamilyDescriptorBuilder.newBuilder(Bytes.toBytes(columnFamily)).build();
            tableDescriptorBuilder.setColumnFamily(columnFamilyDescriptor);
        }
        
        // 创建表
        admin.createTable(tableDescriptorBuilder.build());
        System.out.println("表 " + table.getNameAsString() + " 创建成功！");
    }
    
    /**
     * 向HBase表中插入数据
     * @param namespace 命名空间
     * @param tableName 表名
     * @param rowKey 行键
     * @param columnFamily 列族
     * @param column 列
     * @param value 值
     */
    @Override
    public void insertData(String namespace, String tableName, String rowKey, 
                          String columnFamily, String column, String value) throws Exception {
        // 构建完整表名
        TableName table = TableName.valueOf(namespace + ":" + tableName);
        
        // 获取表对象
        Table hTable = connection.getTable(table);
        
        // 创建Put对象
        Put put = new Put(Bytes.toBytes(rowKey));
        
        // 添加列数据
        put.addColumn(Bytes.toBytes(columnFamily), Bytes.toBytes(column), Bytes.toBytes(value));
        
        // 执行插入
        hTable.put(put);
        
        // 关闭表
        hTable.close();
    }
    
    /**
     * 批量插入数据（优化版 - 使用批量缓存）
     * @param namespace 命名空间
     * @param tableName 表名
     * @param rowKey 行键
     * @param columnFamily 列族
     * @param columns 列名数组
     * @param values 值数组
     */
    public void insertData(String namespace, String tableName, String rowKey, 
                          String columnFamily, String[] columns, String[] values) throws Exception {
        // 构建完整表名
        String fullTableName = namespace + ":" + tableName;
        
        // 创建Put对象
        Put put = new Put(Bytes.toBytes(rowKey));
        
        // 添加列数据
        for (int i = 0; i < columns.length; i++) {
            put.addColumn(Bytes.toBytes(columnFamily), Bytes.toBytes(columns[i]), Bytes.toBytes(values[i]));
        }
        
        // 添加到批量缓存
        batchCache.computeIfAbsent(fullTableName, k -> new ArrayList<>()).add(put);
        
        // 检查是否需要刷新
        checkAndFlush(fullTableName);
    }
    
    /**
     * 检查并刷新缓存
     */
    private void checkAndFlush(String fullTableName) throws Exception {
        List<Put> putList = batchCache.get(fullTableName);
        if (putList == null) return;
        
        long currentTime = System.currentTimeMillis();
        Long lastFlush = lastFlushTime.get(fullTableName);
        
        // 达到批量大小或超过时间间隔，执行刷新
        if (putList.size() >= BATCH_SIZE || 
            (lastFlush != null && currentTime - lastFlush > FLUSH_INTERVAL)) {
            flushBatch(fullTableName);
        }
    }
    
    /**
     * 刷新指定表的批量数据
     */
    private void flushBatch(String fullTableName) throws Exception {
        List<Put> putList = batchCache.get(fullTableName);
        if (putList == null || putList.isEmpty()) return;
        
        BufferedMutator mutator = getOrCreateMutator(fullTableName);
        
        // 批量提交
        synchronized (putList) {
            mutator.mutate(putList);
            mutator.flush();
            
            System.out.println("[批量提交] 表: " + fullTableName + ", 数量: " + putList.size());
            
            putList.clear();
            lastFlushTime.put(fullTableName, System.currentTimeMillis());
        }
    }
    
    /**
     * 获取或创建BufferedMutator
     */
    private BufferedMutator getOrCreateMutator(String fullTableName) throws IOException {
        return mutatorCache.computeIfAbsent(fullTableName, k -> {
            try {
                TableName tableName = TableName.valueOf(fullTableName);
                BufferedMutatorParams params = new BufferedMutatorParams(tableName);
                
                // 配置缓冲区大小（10MB）
                params.writeBufferSize(10 * 1024 * 1024);
                
                return connection.getBufferedMutator(params);
            } catch (IOException e) {
                throw new RuntimeException("创建BufferedMutator失败: " + fullTableName, e);
            }
        });
    }
    
    /**
     * 手动刷新所有缓存
     */
    public void flushAll() throws Exception {
        for (String tableName : batchCache.keySet()) {
            flushBatch(tableName);
        }
    }
    
    /**
     * 关闭资源（优化版 - 先刷新所有缓存再关闭）
     */
    @Override
    public void close() throws Exception {
        try {
            // 刷新所有未提交的数据
            System.out.println("========== 开始刷新所有缓存数据 ==========");
            flushAll();
            System.out.println("========== 缓存数据刷新完成 ==========");
            
            // 关闭所有BufferedMutator
            for (BufferedMutator mutator : mutatorCache.values()) {
                if (mutator != null) {
                    mutator.close();
                }
            }
            mutatorCache.clear();
            
            // 关闭Admin
            if (admin != null) {
                admin.close();
            }
            
            System.out.println("HBaseUtil资源已全部释放");
            
        } catch (Exception e) {
            System.err.println("关闭HBaseUtil资源时出错: " + e.getMessage());
            throw e;
        }
    }
}



