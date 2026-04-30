package tenbeggar.github.io.canal.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.core.ResolvableType;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.convert.ConversionService;
import org.springframework.util.CollectionUtils;
import tenbeggar.github.io.canal.annotation.TableName;
import tenbeggar.github.io.canal.convert.CanalConversionServiceFactory;
import tenbeggar.github.io.canal.handler.CanalMessageHandler;
import tenbeggar.github.io.canal.handler.CanalMessageHandlerException;
import tenbeggar.github.io.canal.interceptor.CanalMessageHandlerInterceptorRegistry;
import tenbeggar.github.io.canal.processor.ParallelCanalMessageProcessor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Canal 客户端配置器
 * <p>
 * 实现 Spring 的 {@link SmartLifecycle} 接口，管理 Canal 客户端的生命周期。
 * 负责：
 * <ul>
 *     <li>创建并配置 Canal 客户端实例</li>
 *     <li>将消息处理器按客户端分组</li>
 *     <li>管理所有 Canal 客户端的启动和停止</li>
 * </ul>
 * </p>
 *
 * @author TenBeggar
 * @since 1.0.0
 */
public class CanalClientConfigurer implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(CanalClientConfigurer.class);

    /**
     * 管理的 Canal 客户端列表
     */
    private final List<CanalClient> canalClients = new ArrayList<>();

    /**
     * 添加 Canal 客户端
     *
     * @param canalClient Canal 客户端
     */
    public void addCanalClient(CanalClient canalClient) {
        canalClients.add(canalClient);
    }

    /**
     * 创建 Canal 客户端配置器（使用默认拦截器注册表和转换服务）
     *
     * @param canalProperties      Canal 配置
     * @param canalMessageHandlers 消息处理器列表
     * @return Canal 客户端配置器
     */
    public static CanalClientConfigurer create(CanalProperties canalProperties, List<CanalMessageHandler> canalMessageHandlers) {
        return CanalClientConfigurer.create(canalProperties, canalMessageHandlers,
                new CanalMessageHandlerInterceptorRegistry(), CanalConversionServiceFactory.create());
    }

    /**
     * 创建 Canal 客户端配置器（使用默认转换服务）
     *
     * @param canalProperties                        Canal 配置
     * @param canalMessageHandlers                   消息处理器列表
     * @param canalMessageHandlerInterceptorRegistry 拦截器注册表
     * @return Canal 客户端配置器
     */
    public static CanalClientConfigurer create(CanalProperties canalProperties,
                                               List<CanalMessageHandler> canalMessageHandlers,
                                               CanalMessageHandlerInterceptorRegistry canalMessageHandlerInterceptorRegistry) {
        return CanalClientConfigurer.create(canalProperties, canalMessageHandlers,
                canalMessageHandlerInterceptorRegistry, CanalConversionServiceFactory.create());
    }

    /**
     * 创建 Canal 客户端配置器（使用默认拦截器注册表）
     *
     * @param canalProperties      Canal 配置
     * @param canalMessageHandlers 消息处理器列表
     * @param conversionService    类型转换服务
     * @return Canal 客户端配置器
     */
    public static CanalClientConfigurer create(CanalProperties canalProperties,
                                               List<CanalMessageHandler> canalMessageHandlers,
                                               ConversionService conversionService) {
        return CanalClientConfigurer.create(canalProperties, canalMessageHandlers,
                new CanalMessageHandlerInterceptorRegistry(), conversionService);
    }

    /**
     * 创建 Canal 客户端配置器（完整参数）
     *
     * @param canalProperties                        Canal 配置
     * @param canalMessageHandlers                   消息处理器列表
     * @param canalMessageHandlerInterceptorRegistry 拦截器注册表
     * @param conversionService                      类型转换服务
     * @return Canal 客户端配置器
     */
    public static CanalClientConfigurer create(CanalProperties canalProperties,
                                               List<CanalMessageHandler> canalMessageHandlers,
                                               CanalMessageHandlerInterceptorRegistry canalMessageHandlerInterceptorRegistry,
                                               ConversionService conversionService) {
        CanalClientConfigurer canalClientConfigurer = new CanalClientConfigurer();

        if (CollectionUtils.isEmpty(canalProperties.getClients())) {
            log.warn("""
                    simple-canal.clients cannot be empty. Please configure the following in application.yaml:
                    
                    simple-canal:
                      clients:
                        dev-canal-client:   # 自定义CanalClient名称
                          host: 127.0.0.1
                          port: 11111
                          destination: dev_instance
                          username: canal
                          password: canal
                          subscribe: "dev.order_info,dev.sub_order_info"
                          batch-size: 1000  # Canal Client 每次拿够batch-size条记录或者超过timeout时间才返回获取到的记录
                          timeout: 1000     # 如果timeout=0，则阻塞至拿到batch-size记录才返回
                          reconnect-count: 3            # 连接失败重试次数，-1表示一直重连且每次重连间隔reconnect-min-interval
                          reconnect-min-interval: 5000  # 最小重连间隔(毫秒)，每次重连间隔为reconnect-min-interval*2^(n-1)，最大不过reconnect-max-interval
                          reconnect-max-interval: 60000 # 最大重连间隔(毫秒)
                        test-canal-client:  # 自定义CanalClient名称
                          zk-servers: 192.168.0.1:2181,192.168.0.2:2181,192.168.0.3:2181
                          destination: test_instance
                          username: canal
                          password: canal
                          subscribe: "test.order_info,test.sub_order_info"
                          batch-size: 100   # Canal Client 每次拿够batch-size条记录或者超过timeout时间才返回获取到的记录
                          timeout: 500      # 如果timeout=0，则阻塞至拿到batch-size记录才返回
                          reconnect-count: -1           # 连接失败重试次数，-1表示一直重连且每次重连间隔reconnect-min-interval
                          reconnect-min-interval: 5000  # 最小重连间隔(毫秒)，每次重连间隔为reconnect-min-interval*2^(n-1)，最大不过reconnect-max-interval
                          reconnect-max-interval: 0     # 最大重连间隔(毫秒)
                    
                    """);
            return canalClientConfigurer;
        }
        if (CollectionUtils.isEmpty(canalMessageHandlers)) {
            log.warn("CanalMessageHandler implementation missing");
            return canalClientConfigurer;
        }

        Map<String, List<CanalMessageHandler>> canalMessageHandlerMap = toCanalMessageHandlerMap(canalMessageHandlers);

        canalProperties.getClients().forEach((clientName, canalConfig) -> {
            List<CanalMessageHandler> currentCanalMessageHandlers = canalMessageHandlerMap.get(clientName);
            ParallelCanalMessageProcessor parallelCanalMessageProcessor = new ParallelCanalMessageProcessor(canalConfig, currentCanalMessageHandlers, canalMessageHandlerInterceptorRegistry, conversionService);

            CanalClient canalClient = new CanalClient(clientName, canalConfig, parallelCanalMessageProcessor);
            canalClientConfigurer.addCanalClient(canalClient);
        });

        return canalClientConfigurer;
    }

    /**
     * 将消息处理器按 Canal 客户端名称分组
     * <p>
     * 从处理器的泛型参数中获取实体类，然后读取 @TableName 注解获取客户端名称，
     * 最后按客户端名称分组。未指定客户端名称的处理器会被添加到所有客户端。
     * </p>
     *
     * @param canalMessageHandlers 消息处理器列表
     * @return 按客户端名称分组的处理器映射
     */
    private static Map<String, List<CanalMessageHandler>> toCanalMessageHandlerMap(List<CanalMessageHandler> canalMessageHandlers) {
        Map<String, List<CanalMessageHandler>> canalMessageHandlerGroupingByClientName = canalMessageHandlers.stream().collect(Collectors.groupingBy(canalMessageHandler -> {
            ResolvableType customCanalMessageHandler = ResolvableType.forInstance(canalMessageHandler).as(CanalMessageHandler.class);
            ResolvableType generic = customCanalMessageHandler.getGeneric(0);
            Class<?> resolve = generic.resolve();
            if (resolve == null) {
                throw new CanalMessageHandlerException(String.format("Cannot convert from %s to CanalMessageHandler<?>", canalMessageHandler.getClass().getSimpleName()));
            }
            TableName tableName = AnnotatedElementUtils.findMergedAnnotation(resolve, TableName.class);
            if (tableName == null) {
                throw new CanalMessageHandlerException(String.format("Please set the @TableName for %s", resolve.getSimpleName()));
            }
            return tableName.canalClientName();
        }));

        List<CanalMessageHandler> defaultCanalMessageHandlers = canalMessageHandlerGroupingByClientName.get("");
        Map<String, List<CanalMessageHandler>> canalMessageHandlerMap = new HashMap<>();
        canalMessageHandlerGroupingByClientName.forEach((clientName, handlers) -> {
            if (!clientName.isEmpty()) {
                if (defaultCanalMessageHandlers != null) {
                    handlers.addAll(defaultCanalMessageHandlers);
                }
                canalMessageHandlerMap.put(clientName, handlers);
            }
        });
        return canalMessageHandlerMap;
    }

    /**
     * 启动所有 Canal 客户端
     * <p>
     * Spring 容器启动完成后自动调用
     * </p>
     */
    @Override
    public void start() {
        canalClients.forEach(CanalClient::start);
    }

    /**
     * 停止所有 Canal 客户端
     * <p>
     * Spring 容器关闭时自动调用
     * </p>
     */
    @Override
    public void stop() {
        canalClients.forEach(CanalClient::stop);
    }

    /**
     * 检查 Canal 客户端是否正在运行
     *
     * @return 只要有一个客户端在运行就返回 true
     */
    @Override
    public boolean isRunning() {
        return canalClients.stream().anyMatch(CanalClient::isRunning);
    }

    /**
     * 获取所有 Canal 客户端
     *
     * @return Canal 客户端列表
     */
    public List<CanalClient> getCanalClients() {
        return canalClients;
    }
}
