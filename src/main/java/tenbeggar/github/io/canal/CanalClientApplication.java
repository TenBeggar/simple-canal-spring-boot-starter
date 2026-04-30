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

/**
 * Canal 客户端自动配置类
 * <p>
 * 负责初始化 Canal 客户端所需的核心组件，包括：
 * <ul>
 *     <li>拦截器注册表</li>
 *     <li>类型转换服务</li>
 *     <li>Canal 客户端配置器</li>
 * </ul>
 * </p>
 *
 * @author TenBeggar
 * @since 1.0.0
 */
@AutoConfiguration
@EnableConfigurationProperties(CanalProperties.class)
public class CanalClientApplication {

    /**
     * 创建 Canal 消息处理器拦截器注册表
     * <p>
     * 当容器中没有该 Bean 时创建，用于管理和排序拦截器
     * </p>
     *
     * @return 拦截器注册表实例
     */
    @Bean
    @ConditionalOnMissingBean(CanalMessageHandlerInterceptorRegistry.class)
    public CanalMessageHandlerInterceptorRegistry canalMessageHandlerInterceptorRegistry() {
        return new CanalMessageHandlerInterceptorRegistry();
    }

    /**
     * 创建 Canal 类型转换服务
     * <p>
     * 当容器中没有名为 "canalConversionService" 的 Bean 时创建，
     * 内置支持 String 到 LocalDate/LocalDateTime/LocalTime 的转换
     * </p>
     *
     * @return 类型转换服务实例
     */
    @Bean
    @ConditionalOnMissingBean(name = "canalConversionService")
    public ConversionService canalConversionService() {
        return CanalConversionServiceFactory.create();
    }

    /**
     * 创建 Canal 客户端配置器
     * <p>
     * 作为 Canal 客户端的核心协调者，负责：
     * <ul>
     *     <li>根据配置创建 Canal 客户端</li>
     *     <li>注册消息处理器</li>
     *     <li>管理客户端生命周期</li>
     * </ul>
     * </p>
     *
     * @param canalProperties                        Canal 配置属性
     * @param canalMessageHandlers                   消息处理器列表
     * @param canalMessageHandlerInterceptorRegistry 拦截器注册表
     * @param canalConversionService                 类型转换服务
     * @return Canal 客户端配置器实例
     */
    @Bean
    @ConditionalOnMissingBean(CanalClientConfigurer.class)
    public CanalClientConfigurer canalClientConfigurer(CanalProperties canalProperties,
                                                       List<CanalMessageHandler> canalMessageHandlers,
                                                       CanalMessageHandlerInterceptorRegistry canalMessageHandlerInterceptorRegistry,
                                                       ConversionService canalConversionService) {
        return CanalClientConfigurer.create(canalProperties, canalMessageHandlers, canalMessageHandlerInterceptorRegistry, canalConversionService);
    }
}
