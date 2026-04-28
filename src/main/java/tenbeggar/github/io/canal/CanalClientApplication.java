package tenbeggar.github.io.canal;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.core.convert.ConversionService;
import tenbeggar.github.io.canal.convert.CanalConversionServiceFactory;
import tenbeggar.github.io.canal.config.CanalClientConfigurer;
import tenbeggar.github.io.canal.config.CanalProperties;
import tenbeggar.github.io.canal.handler.CanalMessageHandler;
import tenbeggar.github.io.canal.interceptor.CanalMessageHandlerInterceptorRegistry;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.autoconfigure.AutoConfiguration;

import java.util.List;

@AutoConfiguration
@EnableConfigurationProperties(CanalProperties.class)
public class CanalClientApplication {

    @Bean
    @ConditionalOnMissingBean(CanalMessageHandlerInterceptorRegistry.class)
    public CanalMessageHandlerInterceptorRegistry canalMessageHandlerInterceptorRegistry() {
        return new CanalMessageHandlerInterceptorRegistry();
    }

    @Bean
    @ConditionalOnMissingBean(name = "canalConversionService")
    public ConversionService canalConversionService() {
        return CanalConversionServiceFactory.create();
    }

    @Bean
    public CanalClientConfigurer canalClientFactory(CanalProperties canalProperties,
                                                    List<CanalMessageHandler> canalMessageHandlers,
                                                    CanalMessageHandlerInterceptorRegistry canalMessageHandlerInterceptorRegistry,
                                                    ConversionService canalConversionService) {
        return CanalClientConfigurer.create(canalProperties, canalMessageHandlers, canalMessageHandlerInterceptorRegistry, canalConversionService);
    }
}
