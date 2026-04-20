package tenbeggar.github.io.canal;

import com.alibaba.otter.canal.client.CanalConnector;
import com.alibaba.otter.canal.client.CanalConnectors;
import com.alibaba.otter.canal.protocol.Message;
import tenbeggar.github.io.canal.processor.CanalMessageProcessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.util.StringUtils;

import java.net.InetSocketAddress;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class CanalClient implements SmartLifecycle {

    private final Logger log = LoggerFactory.getLogger(CanalClient.class);

    private final String clientName;
    private final CanalProperties.CanalConfig canalConfig;
    private final CanalMessageProcessor canalMessageProcessor;

    private CanalConnector canalConnector;
    private ExecutorService executorService;
    private volatile boolean running = false;

    public CanalClient(CanalProperties.CanalConfig canalConfig, CanalMessageProcessor canalMessageProcessor) {
        this("default", canalConfig, canalMessageProcessor);
    }

    public CanalClient(String clientName, CanalProperties.CanalConfig canalConfig, CanalMessageProcessor canalMessageProcessor) {
        this.clientName = clientName;
        this.canalConfig = canalConfig;
        this.canalMessageProcessor = canalMessageProcessor;
    }

    /**
     * 启动Canal客户端
     */
    @Override
    public void start() {
        if (running) {
            return;
        }
        log.info("Canal client starting...");

        // 创建连接器
        if (StringUtils.hasText(canalConfig.getZkServers())) {
            // 集群模式(zookeeper)
            canalConnector = CanalConnectors.newClusterConnector(
                    canalConfig.getZkServers(),
                    canalConfig.getDestination(),
                    canalConfig.getUsername(),
                    canalConfig.getPassword()
            );
        } else {
            // 单机模式
            canalConnector = CanalConnectors.newSingleConnector(
                    new InetSocketAddress(
                            canalConfig.getHost(),
                            canalConfig.getPort()
                    ),
                    canalConfig.getDestination(),
                    canalConfig.getUsername(),
                    canalConfig.getPassword()
            );
        }
        canalConnector.connect();
        canalConnector.subscribe(canalConfig.getSubscribe());
        canalConnector.rollback();

        running = true;

        executorService = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "canal-client-" + clientName);
            t.setDaemon(true);
            return t;
        });
        executorService.execute(this::process);

        log.info("Canal client started successfully");
    }

    /**
     * 处理Canal消息
     */
    private void process() {
        int retry = 0;
        while (running && (canalConfig.getReconnectCount() < 0 || retry <= canalConfig.getReconnectCount())) {
            try {
                // 获取指定数量的数据
                Message message = canalConnector.getWithoutAck(
                        canalConfig.getBatchSize(),
                        canalConfig.getTimeout(),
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
            } catch (Exception e) {
                log.error("Error fetching canal message, retry count: {}", retry, e);
                retry++;

                // 等待后重试
                try {
                    long sleepTime;
                    if (canalConfig.getReconnectCount() < 0) {
                        sleepTime = canalConfig.getReconnectMinInterval();
                    } else {
                        sleepTime = Math.min(
                                (long) (canalConfig.getReconnectMinInterval() * Math.pow(2, retry - 1)),
                                canalConfig.getReconnectMaxInterval()
                        );
                    }
                    TimeUnit.MILLISECONDS.sleep(sleepTime);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                }

                // 尝试重连
                if (canalConfig.getReconnectCount() < 0 || retry <= canalConfig.getReconnectCount()) {
                    reconnect();
                }
            }
        }
    }

    /**
     * 连接器重新连接
     */
    private void reconnect() {
        log.info("Canal client reconnecting...");
        try {
            canalConnector.disconnect();
            canalConnector.connect();
            canalConnector.subscribe(canalConfig.getSubscribe());
            canalConnector.rollback();
            log.info("Canal client reconnected successfully");
        } catch (Exception e) {
            log.error("Canal client reconnected failed", e);
        }
    }

    /**
     * 停止Canal客户端
     */
    @Override
    public void stop() {
        log.info("Canal client stopping...");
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
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
        log.info("Canal client stopped");
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    public String getClientName() {
        return clientName;
    }

    public CanalProperties.CanalConfig getCanalConfig() {
        return canalConfig;
    }

    public CanalMessageProcessor getCanalMessageProcessor() {
        return canalMessageProcessor;
    }
}
