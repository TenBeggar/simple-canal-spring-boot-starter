package tenbeggar.github.io.canal.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.core.ResolvableType;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.convert.ConversionService;
import org.springframework.util.CollectionUtils;
import tenbeggar.github.io.canal.annotation.TableName;
import tenbeggar.github.io.canal.handler.CanalMessageHandler;
import tenbeggar.github.io.canal.handler.CanalMessageHandlerException;
import tenbeggar.github.io.canal.interceptor.CanalMessageHandlerInterceptorRegistry;
import tenbeggar.github.io.canal.processor.ParallelCanalMessageProcessor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class CanalClientConfigurer implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(CanalClientConfigurer.class);

    private final List<CanalClient> canalClients = new ArrayList<>();

    public void addCanalClient(CanalClient canalClient) {
        this.canalClients.add(canalClient);
    }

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

    @Override
    public void start() {
        this.canalClients.forEach(CanalClient::start);
    }

    @Override
    public void stop() {
        this.canalClients.forEach(CanalClient::stop);
    }

    @Override
    public boolean isRunning() {
        return this.canalClients.stream().anyMatch(CanalClient::isRunning);
    }

    public List<CanalClient> getCanalClients() {
        return this.canalClients;
    }
}
