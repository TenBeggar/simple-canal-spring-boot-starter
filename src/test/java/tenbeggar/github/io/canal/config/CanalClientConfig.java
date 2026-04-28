package tenbeggar.github.io.canal.config;

import org.springframework.boot.convert.ApplicationConversionService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.ConversionService;
import tenbeggar.github.io.canal.convert.StringToLocalDateConverter;
import tenbeggar.github.io.canal.convert.StringToLocalDateTimeConverter;
import tenbeggar.github.io.canal.convert.StringToLocalTimeConverter;
import tenbeggar.github.io.canal.interceptor.CanalMessageHandlerInterceptorRegistry;
import tenbeggar.github.io.canal.interceptor.LoggingCanalMessageHandlerInterceptor;

@Configuration
public class CanalClientConfig {

    @Bean
    public CanalMessageHandlerInterceptorRegistry canalMessageHandlerInterceptorRegistry() {
        CanalMessageHandlerInterceptorRegistry canalMessageHandlerInterceptorRegistry = new CanalMessageHandlerInterceptorRegistry();
        canalMessageHandlerInterceptorRegistry.addCanalMessageHandlerInterceptor(new LoggingCanalMessageHandlerInterceptor());
        return canalMessageHandlerInterceptorRegistry;
    }

    @Bean(name = "canalConversionService")
    public ConversionService canalConversionService() {
        ApplicationConversionService applicationConversionService = new ApplicationConversionService();
        applicationConversionService.addConverter(new StringToLocalDateTimeConverter());
        applicationConversionService.addConverter(new StringToLocalDateConverter());
        applicationConversionService.addConverter(new StringToLocalTimeConverter());
        return applicationConversionService;
    }
}
