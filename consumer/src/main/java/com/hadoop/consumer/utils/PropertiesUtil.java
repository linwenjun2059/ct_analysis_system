package com.hadoop.consumer.utils;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * 读取配置文件的工具类
 * 支持本地开发和生产环境配置切换
 */
public class PropertiesUtil {
    
    private static Properties properties = null;
    
    static {
        // 根据环境变量或系统属性选择配置文件
        String env = System.getProperty("app.env", "prod");
        String configFile = "local".equals(env) ? "consumer-local.properties" : "consumer.properties";
        
        System.out.println("加载配置文件: " + configFile);
        
        // 加载配置文件
        InputStream is = ClassLoader.getSystemResourceAsStream(configFile);
        properties = new Properties();
        try {
            if (is != null) {
                properties.load(is);
                System.out.println("配置文件加载成功");
            } else {
                System.err.println("配置文件未找到: " + configFile);
            }
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            if (is != null) {
                try {
                    is.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }
    
    /**
     * 获取配置项的值
     * @param key 配置项的键
     * @return 配置项的值
     */
    public static String getProperty(String key) {
        return properties.getProperty(key);
    }
    
    /**
     * 获取配置项的值，如果不存在则返回默认值
     * @param key 配置项的键
     * @param defaultValue 默认值
     * @return 配置项的值
     */
    public static String getProperty(String key, String defaultValue) {
        return properties.getProperty(key, defaultValue);
    }
    
    /**
     * 打印所有配置（用于调试）
     */
    public static void printAllProperties() {
        System.out.println("========== 当前配置 ==========");
        properties.forEach((key, value) -> {
            System.out.println(key + " = " + value);
        });
        System.out.println("==============================");
    }
}



