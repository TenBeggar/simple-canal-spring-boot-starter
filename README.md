# Simple Canal Spring Boot Starter

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.12-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Java](https://img.shields.io/badge/Java-17-blue.svg)](https://www.oracle.com/java/)
[![Canal](https://img.shields.io/badge/Canal-1.1.8-orange.svg)](https://github.com/alibaba/canal)

一个简单易用的 Spring Boot Starter，用于集成 [Alibaba Canal](https://github.com/alibaba/canal) 数据库变更数据捕获 (CDC)
功能。

## 特性

- 🚀 **开箱即用**：基于 Spring Boot 自动配置，零代码集成
- 🔧 **灵活配置**：支持单机模式和 ZooKeeper 集群模式
- ⚡  **高性能**：不同表的消息并行处理，同一表消息顺序处理
- 🔄 **自动重连**：内置智能重连机制，支持指数退避策略
- 📊 **对象池**：使用 Apache Commons Pool2 复用消息对象，优化内存使用
- 🏷️ **注解支持**：`@TableName`注解简化表名映射，支持多客户端，`@TableField`自定义字段映射，自动驼峰下划线转换
- 🎯 **简化API**：`SimpleCanalMessageHandler`提供`insert/update/delete`分方法处理
- 🛡️ **拦截器链**：支持自定义拦截器，实现`preHandle/postHandle/onError`钩子
- 🔄 **类型转换**：支持自定义类型转换器，内置`String → LocalDate/LocalDateTime/LocalTime`转换器

## 快速开始

### 1. 添加依赖

在maven仓库`~/.m2/settings.xml`或项目的`pom.xml`中添加仓库配置：

```xml

<repositories>
    <repository>
        <id>github</id>
        <name>TenBeggar</name>
        <url>https://maven.pkg.github.com/TenBeggar/simple-canal-spring-boot-starter</url>
    </repository>
</repositories>
```

在`pom.xml`添加依赖：

```xml

<dependency>
    <groupId>io.github.tenbeggar</groupId>
    <artifactId>simple-canal-spring-boot-starter</artifactId>
    <version>2.0.1</version>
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
      username:
      password:
      subscribe: "dev.order_info,dev.sub_order_info"
      batch-size: 1000
      timeout: 1000
      reconnect-count: 5
      reconnect-min-interval: 3000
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
      reconnect-min-interval: 3000
      reconnect-max-interval: 60000
```

### 3. 创建实体类

```java

@TableName(value = "dev.order_info", canalClientName = "dev-canal-client")
public class Order {

    // 字段自动驼峰下划线转换 orderId(实体类) -> order_id(数据库)
    private String orderId;
    private String userId;
    private Integer status;

    @TableField("amount")   // 自定义映射
    private BigDecimal orderAmount;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Byte isDeleted;

    @TableField(exist = false)  // 忽略该字段
    private String tempField;

    // getters and setters
}
```

### 4. 创建消息处理器

```java

@Service
public class OrderCanalMessageHandler implements SimpleCanalMessageHandler<Order> {

    private final Logger log = LoggerFactory.getLogger(OrderCanalMessageHandler.class);

    @Override
    public void insert(Order order) {
        log.info("OrderCanalMessageHandler: insert order = {}", order);
    }

    @Override
    public void update(Order beforeOrder, Order afterOrder) {
        log.info("OrderCanalMessageHandler: update beforeOrder = {}", beforeOrder);
        log.info("OrderCanalMessageHandler: update afterOrder  = {}", afterOrder);
    }

    @Override
    public void delete(Order order) {
        log.info("OrderCanalMessageHandler: delete order = {}", order);
    }
}
```

### 5. 启动应用

启动Spring Boot应用后，Canal客户端会自动连接并开始监听数据库变更。

## 进阶用法

### 自定义拦截器

#### 1. 实现拦截器

```java
public class LoggingCanalMessageHandlerInterceptor implements CanalMessageHandlerInterceptor {

    private final Logger log = LoggerFactory.getLogger(LoggingCanalMessageHandlerInterceptor.class);

    @Override
    public boolean preHandle(CanalMessage canalMessage, CanalMessageContext canalMessageContext) {
        String canalClientName = canalMessageContext.canalClientName();
        String canalMessageHandlerPath = canalMessageContext.canalMessageHandler().getClass().getName();
        log.debug("CanalClient({}): {} preHandle canalMessage = {}", canalClientName, canalMessageHandlerPath, canalMessage);
        return true;
    }

    @Override
    public void postHandle(CanalMessage canalMessage, CanalMessageContext canalMessageContext) {
        String canalClientName = canalMessageContext.canalClientName();
        String canalMessageHandlerPath = canalMessageContext.canalMessageHandler().getClass().getName();
        log.debug("CanalClient({}): {} postHandle canalMessage = {}", canalClientName, canalMessageHandlerPath, canalMessage);
    }

    @Override
    public void onError(CanalMessage canalMessage, CanalMessageContext canalMessageContext, Throwable error) {
        String canalClientName = canalMessageContext.canalClientName();
        String canalMessageHandlerPath = canalMessageContext.canalMessageHandler().getClass().getName();
        log.error("CanalClient({}): {} onError canalMessage = {}", canalClientName, canalMessageHandlerPath, canalMessage, error);
    }
}
```

#### 2. 注册拦截器

```java

@Configuration
public class SimpleCanalConfig {

    @Bean
    public CanalMessageHandlerInterceptorRegistry canalMessageHandlerInterceptorRegistry() {
        CanalMessageHandlerInterceptorRegistry canalMessageHandlerInterceptorRegistry = new CanalMessageHandlerInterceptorRegistry();
        canalMessageHandlerInterceptorRegistry.addCanalMessageHandlerInterceptor(new LoggingCanalMessageHandlerInterceptor());
        return canalMessageHandlerInterceptorRegistry;
    }
}
```

### 自定义类型转换器

#### 1. 实现类型转换器

```java
public class StringToLocalDateTimeConverter implements Converter<String, LocalDateTime> {

    private static final List<String> FORMATS = Arrays.asList(
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd HH:mm:ss.SSS",
            "yyyy-MM-dd'T'HH:mm:ss.SSS"
    );

    @Override
    public LocalDateTime convert(@NonNull String source) {
        if (!StringUtils.hasText(source)) {
            return null;
        }
        String trimmed = source.trim();
        for (String format : FORMATS) {
            try {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern(format);
                return LocalDateTime.parse(trimmed, formatter);
            } catch (DateTimeParseException ignored) {
                // Try next format
            }
        }
        throw new DateTimeParseException("Unable to parse date time: " + trimmed, trimmed, 0);
    }
}
```

#### 2. 注册类型转换器

```java

@Configuration
public class SimpleCanalConfig {

    @Bean(name = "canalConversionService") // Bean 名称一定得是 canalConversionService
    public ConversionService canalConversionService() {
        ApplicationConversionService applicationConversionService = new ApplicationConversionService();
        applicationConversionService.addConverter(new StringToLocalDateTimeConverter());
        return applicationConversionService;
    }
}
```

## 配置说明

### Canal客户端配置

| 配置项                      | 类型      | 默认值         | 说明                                                                                     |
|:-------------------------|:--------|:------------|:---------------------------------------------------------------------------------------|
| `host`                   | String  | `127.0.0.1` | Canal 服务器地址(单机模式)                                                                      |
| `port`                   | Integer | `11111`     | Canal 服务器端口(单机模式)                                                                      |
| `zk-servers`             | String  | -           | ZooKeeper 服务器地址(集群模式)，格式：'host1:port1,host2:port2'，空字符串表示单机模式                          |
| `destination`            | String  | -           | Canal 实例名，必填                                                                           |
| `username`               | String  | `""`        | Canal 用户名                                                                              |
| `password`               | String  | `""`        | Canal 密码                                                                               |
| `subscribe`              | String  | `.*\\..*`   | 订阅的数据库表，支持正则表达式，多个用逗号分隔                                                                |
| `batch-size`             | Integer | `1000`      | 批量获取数量，必须大于 0，CanalClient 每次拿够 batch-size 条记录或者超过 timeout 时间才返回获取到的记录                  |
| `timeout`                | Long    | `1000`      | 获取超时时间(毫秒)，如果 timeout=0，则阻塞至拿到 batch-size 记录才返回                                        |
| `reconnect-count`        | Integer | `-1`        | 失败重连次数，-1 表示一直重连且每次重连间隔 reconnect-min-interval                                         |
| `reconnect-min-interval` | Long    | `3000`      | 最小重连间隔(毫秒)，必须大于等于 0，每次重连间隔为 reconnect-min-interval*2^(n-1)，最大不过 reconnect-max-interval |
| `reconnect-max-interval` | Long    | `60000`     | 最大重连间隔(毫秒)，必须大于最小重连间隔                                                                  |

> **注意**：重连间隔策略为 `reconnect-min-interval * 2^(n-1)`，最大不超过 `reconnect-max-interval`

## 架构设计

### 核心组件

1. **CanalClient**：Canal 客户端，负责连接 Canal 服务器、获取消息
2. **ParallelCanalMessageProcessor**：并行消息处理器，按表分组并行处理
3. **CanalMessageHandler** / **SimpleCanalMessageHandler**：业务处理器接口
4. **CanalMessageHandlerAdapter**：消息处理器适配器，处理实体映射
5. **CanalMessageHandlerInterceptor**：拦截器接口
6. **CanalMessagePool**：消息对象池，优化内存使用

### 处理流程

```
Canal Server → CanalClient → ParallelCanalMessageProcessor 
                                    ↓
                        CanalMessageHandlerInterceptor (preHandle)
                                    ↓
                        CanalMessageHandlerAdapter (实体转换)
                                    ↓
                        SimpleCanalMessageHandler (insert/update/delete)
                                    ↓
                        CanalMessageHandlerInterceptor (postHandle/onError)
```

### 并行处理策略

- **不同表**：完全并行处理，互不干扰
- **同一表**：顺序处理，保证消息顺序性
- **线程池**：为每个表创建专用处理线程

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

### 4. 如何处理类型转换错误？

- 2.0.0+ 版本内置了常用类型转换器
- 可自定义 ConversionService 添加更多类型支持

## 版本历史

当前版本：**2.0.2**

### 2.0.2 (2026-05-06)

- 🐛 修复拦截器链匹配逻辑错误
- ♻️ 提取`CanalMessageParser`抽象类

### 2.0.1 (2026-04-30)

- 📝 完善 JavaDoc 文档，提升代码可读性
- ⚡ 优化`ParallelCanalMessageProcessor`资源关闭
- 🐛 修复异常处理顺序问题

### 2.0.0 (2026-04-24)

- ✨ 新增`SimpleCanalMessageHandler`简化消息处理
- ✨ 新增完整的拦截器链支持`CanalMessageHandlerInterceptor`
- ⚡ 增强`@TableName`注解，支持指定`canalClientName`接收消息
- ⚡ 增强`@TableField`注解，支持忽略字段`exist=false`
- ✨ 内置类型转换器，支持 LocalDate/LocalDateTime/LocalTime
- ✨ 使用 MethodHandles/VarHandles 优化反射性能
- 🗑️ 移除`CanalMessageFailureProcessor`失败处理器
- 📦 重构包结构，优化代码组织

### 从 1.x 升级

1. 更新依赖版本到`2.0.1`
2. 处理器建议实现`SimpleCanalMessageHandler`替代`CanalMessageHandler`
3. `@TableName`注解新增`canalClientName`属性，用于多客户端场景
4. 失败处理逻辑改用拦截器实现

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

**提示**:
在使用前请确保已正确部署和配置Canal服务器。有关Canal服务器的部署和配置，请参考[官方文档](https://github.com/alibaba/canal/wiki)。
