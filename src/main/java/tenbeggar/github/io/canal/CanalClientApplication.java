package tenbeggar.github.io.canal;

import tenbeggar.github.io.canal.handler.CanalMessageHandler;
import tenbeggar.github.io.canal.processor.ParallelCanalMessageProcessor;
import tenbeggar.github.io.canal.utils.NameConverterUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.support.BeanDefinitionBuilder;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationContext;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.event.EventListener;

import java.util.List;

@AutoConfiguration
@ConditionalOnClass(CanalClient.class)
@EnableConfigurationProperties(CanalProperties.class)
public class CanalClientApplication {

    private final Logger log = LoggerFactory.getLogger(ParallelCanalMessageProcessor.class);

    private final ApplicationContext applicationContext;

    private final CanalProperties canalProperties;
    private final List<CanalMessageHandler> canalMessageHandlers;

    public CanalClientApplication(ApplicationContext applicationContext, CanalProperties canalProperties, List<CanalMessageHandler> canalMessageHandlers) {
        this.applicationContext = applicationContext;
        this.canalProperties = canalProperties;
        this.canalMessageHandlers = canalMessageHandlers;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void initCanalClients() {
        if (canalProperties == null) {
            return;
        }
        if (canalProperties.getClients() == null || canalProperties.getClients().isEmpty()) {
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
            return;
        }
        if (canalMessageHandlers == null || canalMessageHandlers.isEmpty()) {
            log.info("CanalMessageHandler implementation missing");
            return;
        }

        DefaultListableBeanFactory beanFactory = (DefaultListableBeanFactory) applicationContext.getAutowireCapableBeanFactory();

        ParallelCanalMessageProcessor parallelCanalMessageProcessor = new ParallelCanalMessageProcessor(canalProperties, canalMessageHandlers);

        canalProperties.getClients().forEach((clientName, canalConfig) -> {
            String beanName = NameConverterUtils.kebabToCamel(clientName);

            BeanDefinitionBuilder beanDefinitionBuilder = BeanDefinitionBuilder
                    .genericBeanDefinition(CanalClient.class)
                    .addConstructorArgValue(clientName)
                    .addConstructorArgValue(canalConfig)
                    .addConstructorArgValue(parallelCanalMessageProcessor)
                    .setInitMethodName("start")
                    .setDestroyMethodName("stop")
                    .setScope(BeanDefinition.SCOPE_SINGLETON);
            beanFactory.registerBeanDefinition(beanName, beanDefinitionBuilder.getBeanDefinition());
            beanFactory.getBean(beanName);
        });
    }
}
