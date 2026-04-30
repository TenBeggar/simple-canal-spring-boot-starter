package tenbeggar.github.io.canal.config;

import jakarta.validation.Valid;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

import java.util.HashMap;
import java.util.Map;

/**
 * Canal 配置属性
 * <p>
 * 对应配置文件中的 simple-canal 前缀，
 * 支持配置多个 Canal 客户端实例
 * </p>
 *
 * @author TenBeggar
 * @since 1.0.0
 */
@Component
@ConfigurationProperties(prefix = "simple-canal")
@Validated
public class CanalProperties {

    /**
     * Canal 客户端配置映射（客户端名称 -> 配置）
     */
    @Valid
    private Map<String, CanalClientProperties> clients = new HashMap<>();

    /**
     * 获取所有 Canal 客户端配置
     *
     * @return 客户端配置映射
     */
    public Map<String, CanalClientProperties> getClients() {
        return clients;
    }

    /**
     * 设置 Canal 客户端配置
     *
     * @param clients 客户端配置映射
     */
    public void setClients(Map<String, CanalClientProperties> clients) {
        this.clients = clients;
    }
}
