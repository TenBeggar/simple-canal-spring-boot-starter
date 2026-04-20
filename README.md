# Simple Canal Spring Boot Starter

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.12-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Java](https://img.shields.io/badge/Java-17-blue.svg)](https://www.oracle.com/java/)

一个简单易用的Spring Boot Starter，用于集成Alibaba Canal数据库变更数据捕获（CDC）功能。

## 特性

- 🚀 **开箱即用**：基于Spring Boot自动配置，零代码集成
- 🔧 **灵活配置**：支持单机模式和ZooKeeper集群模式
- ⚡ **高性能**：并行处理不同表的消息，同一表消息顺序处理
- 🔄 **自动重连**：内置智能重连机制，支持指数退避策略
- 🛡️ **容错处理**：消息处理失败重试和错误处理机制
- 📊 **对象池**：使用Apache Commons Pool2优化内存使用
- 🏷️ **注解支持**：`@TableName`注解简化表名映射

## 快速开始

### 1. 添加依赖

在maven仓库`~/.m2/settings.xml`或项目的`pom.xml`中添加仓库配置：

```xml
<repositories>
    <repository>
        <id>github</id>
        <name>TenBeggar</name>
        <url>https://maven.pkg.github.com/TenBeggar/*</url>
    </repository>
</repositories>
```

在`pom.xml`添加依赖：

```xml
<dependency>
    <groupId>io.github.tenbeggar</groupId>
    <artifactId>simple-canal-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

### 2. 配置Canal客户端

在`application.yaml`中添加配置：

```yaml
simple-canal:
  clients:
    # 单机模式示例
    dev-canal-client:
      host: 127.0.0.1
      port: 11111
      destination: dev_instance
      username: canal
      password: canal
      subscribe: "dev.order_info,dev.sub_order_info"
      batch-size: 1000
      timeout: 1000
      reconnect-count: 5
      reconnect-min-interval: 5000
      reconnect-max-interval: 60000
    
    # 集群模式示例
    test-canal-client:
      zk-servers: 192.168.0.1:2181,192.168.0.2:2181,192.168.0.3:2181
      destination: test_instance
      username: canal
      password: canal
      subscribe: "test.order_info,test.sub_order_info"
      batch-size: 1000
      timeout: 1000
      reconnect-count: -1  # -1表示无限重连
      reconnect-min-interval: 5000
      reconnect-max-interval: 0
  
  message-processor:
    retry-count: 3  # 消息处理失败重试次数
```

### 3. 创建消息处理器

```java
@Service
public class OrderCanalMessageHandler implements CanalMessageHandler<OrderCanalMessageHandler.Order> {

    private final Logger log = LoggerFactory.getLogger(OrderCanalMessageHandler.class);

    @Override
    public void process(CanalMessageType canalMessageType, Order beforeOrder, Order afterOrder) {
        log.info("收到订单变更事件: type={}", canalMessageType);
        log.info("变更前: {}", beforeOrder);
        log.info("变更后: {}", afterOrder);
        
        // 处理业务逻辑，如：
        // - 更新缓存
        // - 发送消息队列
        // - 同步到搜索引擎
        // - 触发业务流程
    }

    @TableName("test.order_info")
    public static class Order {
        private Long userId;
        private String orderId;
        private Integer status;
        private BigDecimal orderAmount;
        private LocalDateTime createTime;
        private LocalDateTime updateTime;
        private Byte isDeleted;
        
        // getters and setters
    }
}
```

### 4. 启动应用

启动Spring Boot应用后，Canal客户端会自动连接并开始监听数据库变更。

## 配置说明

### Canal客户端配置

| 配置项 | 类型 | 默认值 | 说明 |
|--------|------|--------|------|
| `host` | String | `127.0.0.1` | Canal服务器地址（单机模式） |
| `port` | Integer | `11111` | Canal服务器端口（单机模式） |
| `zk-servers` | String | - | ZooKeeper服务器地址（集群模式） |
| `destination` | String | - | Canal实例名，必填 |
| `username` | String | `canal` | 用户名 |
| `password` | String | `canal` | 密码 |
| `subscribe` | String | `.*\\..*` | 订阅的表，支持正则表达式 |
| `batch-size` | Integer | `1000` | 批量获取数量 |
| `timeout` | Long | `1000` | 获取超时时间（毫秒） |
| `reconnect-count` | Integer | `-1` | 重连次数，-1表示无限重连 |
| `reconnect-min-interval` | Long | `5000` | 最小重连间隔（毫秒） |
| `reconnect-max-interval` | Long | `60000` | 最大重连间隔（毫秒） |

### 消息处理器配置

| 配置项 | 类型 | 默认值 | 说明 |
|--------|------|--------|------|
| `retry-count` | Integer | `1` | 消息处理失败重试次数 |

## 架构设计

### 核心组件

1. **CanalClient**：Canal客户端，负责连接Canal服务器、获取消息
2. **ParallelCanalMessageProcessor**：并行消息处理器，按表分组并行处理
3. **CanalMessageHandler**：业务处理器接口，用户实现具体业务逻辑
4. **CanalMessagePool**：消息对象池，优化内存使用

### 处理流程

```
Canal Server → CanalClient → ParallelCanalMessageProcessor → CanalMessageHandler
     ↑              ↑                  ↑                          ↑
数据库变更     获取变更消息      按表分组并行处理          用户业务逻辑处理
```

### 并行处理策略

- **不同表**：完全并行处理，互不干扰
- **同一表**：顺序处理，保证消息顺序性
- **线程池**：为每个表创建专用处理线程

## 高级功能

### 自定义失败处理器

```java
@Component
public class CustomFailureProcessor implements CanalMessageFailureProcessor {
    
    @Override
    public void processFailure(CanalMessageHandler<?> handler, CanalMessage message, Throwable throwable) {
        // 自定义失败处理逻辑，如：
        // - 记录到死信队列
        // - 发送告警通知
        // - 重试特定次数后放弃
        log.error("消息处理失败: handler={}, message={}", handler.getClass(), message, throwable);
    }
}
```

### 多数据源支持

支持配置多个Canal客户端，监听不同的数据库实例：

```yaml
simple-canal:
  clients:
    order-db-client:
      host: 192.168.1.100
      port: 11111
      destination: order_instance
      subscribe: "order_db.*"
    
    user-db-client:
      host: 192.168.1.101
      port: 11111
      destination: user_instance
      subscribe: "user_db.*"
```

## 开发指南

### 构建项目

```bash
mvn clean package
```

### 运行测试

```bash
mvn test
```

### 发布到本地Maven仓库

```bash
mvn clean install
```

## 常见问题

### 1. 连接失败怎么办？

- 检查Canal服务器是否正常运行
- 确认网络连接是否通畅
- 验证用户名密码是否正确
- 查看日志中的详细错误信息

### 2. 消息处理慢怎么办？

- 调整`batch-size`参数，减少单次处理量
- 优化业务处理逻辑
- 考虑使用异步处理
- 检查数据库性能

### 3. 如何保证消息顺序？

- 同一表的消息会保持顺序处理
- 不同表的消息可以并行处理
- 如果需要全局顺序，请使用单表或单线程处理

## 版本历史

- **1.0.0** (2026-04-20): 初始版本发布

## 许可证

本项目基于 [MIT License](LICENSE) 开源。

## 贡献

欢迎提交Issue和Pull Request！

## 联系方式

- GitHub: [TenBeggar](https://github.com/TenBeggar)
- 项目地址: [simple-canal-spring-boot-starter](https://github.com/TenBeggar/simple-canal-spring-boot-starter)

## 相关项目

- [Alibaba Canal](https://github.com/alibaba/canal): 阿里巴巴MySQL数据库binlog的增量订阅&消费组件
- [Spring Boot](https://spring.io/projects/spring-boot): Spring Boot框架

---

**提示**: 在使用前请确保已正确部署和配置Canal服务器。有关Canal服务器的部署和配置，请参考[官方文档](https://github.com/alibaba/canal/wiki)。