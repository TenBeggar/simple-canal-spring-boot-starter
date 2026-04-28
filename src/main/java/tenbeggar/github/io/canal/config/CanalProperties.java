package tenbeggar.github.io.canal.config;

import jakarta.validation.Valid;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

import java.util.HashMap;
import java.util.Map;

/**
 * Canal Client 配置
 */
@Component
@ConfigurationProperties(prefix = "simple-canal")
@Validated
public class CanalProperties {

    @Valid
    private Map<String, CanalClientProperties> clients = new HashMap<>();

    public Map<String, CanalClientProperties> getClients() {
        return clients;
    }

    public void setClients(Map<String, CanalClientProperties> clients) {
        this.clients = clients;
    }
}
