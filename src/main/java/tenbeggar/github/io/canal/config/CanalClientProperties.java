package tenbeggar.github.io.canal.config;

import jakarta.validation.constraints.*;

/**
 * 单个 Canal 客户端的配置属性
 * <p>
 * 支持单机模式和 Zookeeper 集群模式，配置连接参数、订阅规则、
 * 批量获取大小、超时时间、重连策略等
 * </p>
 *
 * @author TenBeggar
 * @since 1.0.0
 */
public class CanalClientProperties {

    /**
     * ZooKeeper 服务器地址(集群模式)，格式：'host1:port1,host2:port2'，空字符串表示单机模式
     */
    @Pattern(regexp = "^(|([a-zA-Z0-9.-]+:\\d+)(,[a-zA-Z0-9.-]+:\\d+)*)$",
            message = "zkServers格式错误，应为空或'host1:port1,host2:port2'格式")
    private String zkServers;

    /**
     * Canal 服务器地址(单机模式)
     */
    private String host = "127.0.0.1";

    /**
     * Canal 服务器端口(单机模式)
     */
    private Integer port = 11111;

    /**
     * Canal 实例名，必填
     */
    @NotBlank(message = "destination不能为空")
    private String destination;

    /**
     * Canal 用户名
     */
    private String username = "";

    /**
     * Canal 密码
     */
    private String password = "";

    /**
     * 订阅的数据库表，支持正则表达式，多个用逗号分隔
     */
    private String subscribe = ".*\\..*";

    /**
     * 批量获取数量，必须大于 0，CanalClient 每次拿够 batch-size 条记录或者超过 timeout 时间才返回获取到的记录
     */
    @Min(value = 1, message = "batchSize必须大于0")
    private Integer batchSize = 1000;

    /**
     * 获取超时时间(毫秒)，如果 timeout=0，则阻塞至拿到 batch-size 记录才返回
     */
    @Min(value = 0, message = "timeout必须大于等于0")
    private Long timeout = 1000L;

    /**
     * 失败重连次数，-1 表示一直重连且每次重连间隔 reconnect-min-interval
     */
    private Integer reconnectCount = -1;

    /**
     * 最小重连间隔(毫秒)，必须大于等于 0，每次重连间隔为 reconnect-min-interval*2^(n-1)，最大不过 reconnect-max-interval
     */
    @Min(value = 0, message = "reconnectMinInterval必须大于等于0")
    private Long reconnectMinInterval = 3 * 1000L;

    /**
     * 最大重连间隔(毫秒)，必须大于最小重连间隔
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
