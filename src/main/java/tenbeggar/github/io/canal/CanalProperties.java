package tenbeggar.github.io.canal;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Canal Client 配置
 */
@Component
@ConfigurationProperties(prefix = "simple-canal")
public class CanalProperties {

    @Valid
    private Map<String, CanalConfig> clients = new HashMap<>();
    @Valid
    private MessageProcessorConfig messageProcessor;

    public static class CanalConfig {

        /**
         * ZooKeeper服务器地址
         */
        @Pattern(regexp = "^(|([a-zA-Z0-9.-]+:\\d+)(,[a-zA-Z0-9.-]+:\\d+)*)$",
                message = "zkServers格式错误，应为空或'host1:port1,host2:port2'格式")
        private String zkServers;

        /**
         * Canal服务器地址
         */
        private String host = "127.0.0.1";

        /**
         * Canal服务器端口
         */
        @Min(value = 1, message = "端口必须大于0")
        @Max(value = 65535, message = "端口不能超过65535")
        private Integer port = 11111;

        /**
         * 实例名
         */
        @NotBlank(message = "destination不能为空")
        private String destination;

        /**
         * 用户名
         */
        private String username = "canal";

        /**
         * 密码
         */
        private String password = "canal";

        /**
         * 订阅的数据库表，为空时订阅所有
         */
        private String subscribe = ".*\\..*";

        /**
         * 批量获取数量
         */
        @Min(value = 1, message = "batchSize必须大于0")
        private Integer batchSize = 1000;

        /**
         * 超时时间(毫秒)
         */
        @Min(value = 0, message = "batchSize必须大于等于0")
        private Long timeout = 1000L;

        /**
         * 重连次数，-1表示无限重连
         */
        private Integer reconnectCount = -1;

        /**
         * 最小重连间隔(毫秒)
         */
        private Long reconnectMinInterval = 5 * 1000L;

        /**
         * 最大重连间隔(毫秒)
         */
        private Long reconnectMaxInterval = 60 * 1000L;

        @AssertTrue(message = "单机模式必须指定host和port")
        public boolean isSingleModeValid() {
            if (zkServers == null || zkServers.trim().isEmpty()) {
                return host != null && !host.trim().isEmpty() && port != null;
            }
            return true;
        }

        // 验证: 最大重连间隔 >= 最小重连间隔
        @AssertTrue(message = "reconnectMaxInterval必须大于等于reconnectMinInterval")
        public boolean isReconnectIntervalValid() {
            return reconnectMaxInterval >= reconnectMinInterval;
        }

        public String getZkServers() {
            return zkServers;
        }

        public void setZkServers(String zkServers) {
            this.zkServers = zkServers;
        }

        public String getHost() {
            return host;
        }

        public void setHost(String host) {
            this.host = host;
        }

        public Integer getPort() {
            return port;
        }

        public void setPort(Integer port) {
            this.port = port;
        }

        public String getDestination() {
            return destination;
        }

        public void setDestination(String destination) {
            this.destination = destination;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }

        public String getSubscribe() {
            return subscribe;
        }

        public void setSubscribe(String subscribe) {
            this.subscribe = subscribe;
        }

        public Integer getBatchSize() {
            return batchSize;
        }

        public void setBatchSize(Integer batchSize) {
            this.batchSize = batchSize;
        }

        public Long getTimeout() {
            return timeout;
        }

        public void setTimeout(Long timeout) {
            this.timeout = timeout;
        }

        public Integer getReconnectCount() {
            return reconnectCount;
        }

        public void setReconnectCount(Integer reconnectCount) {
            this.reconnectCount = reconnectCount;
        }

        public Long getReconnectMinInterval() {
            return reconnectMinInterval;
        }

        public void setReconnectMinInterval(Long reconnectMinInterval) {
            this.reconnectMinInterval = reconnectMinInterval;
        }

        public Long getReconnectMaxInterval() {
            return reconnectMaxInterval;
        }

        public void setReconnectMaxInterval(Long reconnectMaxInterval) {
            this.reconnectMaxInterval = reconnectMaxInterval;
        }
    }

    public static class MessageProcessorConfig {

        /**
         * 处理器执行失败重试次数
         */
        @Min(value = 1, message = "retry-count must be greater than or equal to 1")
        private Integer retryCount = 1;

        public Integer getRetryCount() {
            return retryCount;
        }

        public void setRetryCount(Integer retryCount) {
            this.retryCount = retryCount;
        }
    }

    public Map<String, CanalConfig> getClients() {
        return clients;
    }

    public void setClients(Map<String, CanalConfig> clients) {
        this.clients = clients;
    }

    public MessageProcessorConfig getMessageProcessor() {
        return messageProcessor;
    }

    public void setMessageProcessor(MessageProcessorConfig messageProcessor) {
        this.messageProcessor = messageProcessor;
    }
}
