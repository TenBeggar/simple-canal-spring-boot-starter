package tenbeggar.github.io.canal.config;

import com.alibaba.otter.canal.client.CanalConnector;
import com.alibaba.otter.canal.client.CanalConnectors;
import com.alibaba.otter.canal.protocol.Message;
import org.springframework.context.SmartLifecycle;
import tenbeggar.github.io.canal.processor.CanalMessageProcessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.StringUtils;

import java.net.InetSocketAddress;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Canal 客户端，负责与 Canal 服务器通信并获取变更数据
 * <p>
 * 主要功能：
 * <ul>
 *     <li>连接 Canal 服务器（单机或 Zookeeper 集群模式）</li>
 *     <li>订阅并获取 binlog 变更数据</li>
 *     <li>自动重连机制</li>
 *     <li>将消息委托给处理器处理</li>
 * </ul>
 * </p>
 *
 * @author TenBeggar
 * @since 1.0.0
 */
public class CanalClient implements SmartLifecycle {

    private final Logger log = LoggerFactory.getLogger(CanalClient.class);

    /**
     * Canal 客户端名称，用于标识不同的客户端实例
     */
    private final String canalClientName;

    /**
     * Canal 客户端配置
     */
    private final CanalClientProperties canalClientProperties;

    /**
     * Canal 消息处理器
     */
    private final CanalMessageProcessor canalMessageProcessor;

    /**
     * Canal 连接器
     */
    private CanalConnector canalConnector;

    /**
     * 消息获取和处理的执行器服务
     */
    private ExecutorService executorService;

    /**
     * 客户端运行状态标识
     */
    private volatile boolean running = false;

    /**
     * 构造 Canal 客户端
     *
     * @param canalClientName       客户端名称
     * @param canalClientProperties 客户端配置
     * @param canalMessageProcessor 消息处理器
     */
    public CanalClient(String canalClientName, CanalClientProperties canalClientProperties, CanalMessageProcessor canalMessageProcessor) {
        this.canalClientName = canalClientName;
        this.canalClientProperties = canalClientProperties;
        this.canalMessageProcessor = canalMessageProcessor;
    }

    /**
     * 启动 Canal 客户端
     * <p>
     * 初始化连接器，建立连接，订阅指定的表，然后启动消息获取线程
     * </p>
     */
    @Override
    public void start() {
        if (running) {
            return;
        }
        log.info("CanalClient({}) starting...", canalClientName);

        // 创建连接器
        if (StringUtils.hasText(canalClientProperties.getZkServers())) {
            // 集群模式(zookeeper)
            canalConnector = CanalConnectors.newClusterConnector(
                    canalClientProperties.getZkServers(),
                    canalClientProperties.getDestination(),
                    canalClientProperties.getUsername(),
                    canalClientProperties.getPassword()
            );
        } else {
            // 单机模式
            canalConnector = CanalConnectors.newSingleConnector(
                    new InetSocketAddress(
                            canalClientProperties.getHost(),
                            canalClientProperties.getPort()
                    ),
                    canalClientProperties.getDestination(),
                    canalClientProperties.getUsername(),
                    canalClientProperties.getPassword()
            );
        }
        canalConnector.connect();
        canalConnector.subscribe(canalClientProperties.getSubscribe());
        canalConnector.rollback();

        running = true;

        executorService = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "canal-client-" + canalClientName);
            t.setDaemon(true);
            return t;
        });
        executorService.execute(this::process);

        log.info("CanalClient({}) started successfully", canalClientName);
    }

    /**
     * 处理 Canal 消息的主循环
     * <p>
     * 持续从 Canal 服务器获取消息，处理成功后确认，
     * 失败时根据配置进行重试和重连
     * </p>
     */
    private void process() {
        int retry = 0;
        while (running && (canalClientProperties.getReconnectCount() < 0 || retry <= canalClientProperties.getReconnectCount())) {
            try {
                // 获取指定数量的数据
                Message message = canalConnector.getWithoutAck(
                        canalClientProperties.getBatchSize(),
                        canalClientProperties.getTimeout(),
                        TimeUnit.MILLISECONDS
                );

                long batchId = message.getId();
                int size = message.getEntries().size();

                if (batchId == -1 || size == 0) {
                    TimeUnit.MILLISECONDS.sleep(1000);
                    continue;
                }

                // 处理消息
                canalMessageProcessor.processMessage(message);

                // 提交确认
                canalConnector.ack(batchId);

                // 成功处理后重置重试次数
                retry = 0;
            } catch (Throwable error) {
                log.error("CanalClient({}) Error fetching canal message, retry count: {}", canalClientName, retry, error);
                retry++;

                // 等待后重试
                try {
                    long sleepTime;
                    if (canalClientProperties.getReconnectCount() < 0) {
                        sleepTime = canalClientProperties.getReconnectMinInterval();
                    } else {
                        sleepTime = Math.min(
                                (long) (canalClientProperties.getReconnectMinInterval() * Math.pow(2, retry - 1)),
                                canalClientProperties.getReconnectMaxInterval()
                        );
                    }
                    TimeUnit.MILLISECONDS.sleep(sleepTime);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                }

                // 尝试重连
                if (canalClientProperties.getReconnectCount() < 0 || retry <= canalClientProperties.getReconnectCount()) {
                    reconnect();
                }
            }
        }
    }

    /**
     * 重新连接 Canal 服务器
     * <p>
     * 断开现有连接并重新建立连接，重新订阅表
     * </p>
     */
    private void reconnect() {
        log.info("CanalClient({}) reconnecting...", canalClientName);
        try {
            canalConnector.disconnect();
            canalConnector.connect();
            canalConnector.subscribe(canalClientProperties.getSubscribe());
            canalConnector.rollback();
            log.info("CanalClient({}) reconnected successfully", canalClientName);
        } catch (Exception e) {
            log.error("CanalClient({}) reconnected failed", canalClientName, e);
        }
    }

    /**
     * 停止 Canal 客户端
     * <p>
     * 设置运行状态为 false，断开连接器连接，关闭处理器和执行器服务
     * </p>
     */
    @Override
    public void stop() {
        log.info("CanalClient({}) stopping...", canalClientName);
        running = false;
        if (canalConnector != null) {
            canalConnector.disconnect();
        }
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(30 * 1000, TimeUnit.MILLISECONDS)) {
                executorService.shutdownNow();
            }
            canalMessageProcessor.close();
        } catch (InterruptedException e) {
            log.error("CanalClient({}) stop failed", canalClientName, e);
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
        log.info("CanalClient({}) stopped", canalClientName);
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    public String getCanalClientName() {
        return canalClientName;
    }

    public CanalClientProperties getCanalClientConfig() {
        return canalClientProperties;
    }

    public CanalMessageProcessor getCanalMessageProcessor() {
        return canalMessageProcessor;
    }
}
