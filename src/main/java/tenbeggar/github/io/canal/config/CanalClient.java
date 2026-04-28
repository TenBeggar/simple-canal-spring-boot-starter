package tenbeggar.github.io.canal.config;

import com.alibaba.otter.canal.client.CanalConnector;
import com.alibaba.otter.canal.client.CanalConnectors;
import com.alibaba.otter.canal.protocol.Message;
import tenbeggar.github.io.canal.processor.CanalMessageProcessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.StringUtils;

import java.net.InetSocketAddress;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class CanalClient {

    private final Logger log = LoggerFactory.getLogger(CanalClient.class);

    private final String canalClientName;
    private final CanalClientProperties canalClientProperties;
    private final CanalMessageProcessor canalMessageProcessor;

    private CanalConnector canalConnector;
    private ExecutorService executorService;
    private volatile boolean running = false;

    public CanalClient(String canalClientName, CanalClientProperties canalClientProperties, CanalMessageProcessor canalMessageProcessor) {
        this.canalClientName = canalClientName;
        this.canalClientProperties = canalClientProperties;
        this.canalMessageProcessor = canalMessageProcessor;
    }

    /**
     * 启动Canal客户端
     */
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
     * 处理Canal消息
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
     * 连接器重新连接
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
     * 停止Canal客户端
     */
    public void stop() {
        log.info("CanalClient({}) stopping...", canalClientName);
        running = false;
        if (canalConnector != null) {
            canalConnector.disconnect();
        }
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(5, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            log.error("CanalClient({}) stop failed", canalClientName, e);
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
        log.info("CanalClient({}) stopped", canalClientName);
    }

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
