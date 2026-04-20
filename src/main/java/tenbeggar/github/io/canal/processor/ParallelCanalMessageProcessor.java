package tenbeggar.github.io.canal.processor;

import com.alibaba.otter.canal.protocol.CanalEntry;
import com.alibaba.otter.canal.protocol.Message;
import tenbeggar.github.io.canal.CanalProperties;
import tenbeggar.github.io.canal.handler.CanalMessageHandler;
import tenbeggar.github.io.canal.handler.CanalMessageHandlerAdapter;
import tenbeggar.github.io.canal.utils.CanalMessage;
import tenbeggar.github.io.canal.utils.CanalMessagePool;
import tenbeggar.github.io.canal.utils.CanalMessageType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * 并行处理Canal消息的处理总线
 * 不同表的消息可以并行处理，同一表的消息保持顺序处理
 */
public class ParallelCanalMessageProcessor implements CanalMessageProcessor, DisposableBean {

    private final Logger log = LoggerFactory.getLogger(ParallelCanalMessageProcessor.class);

    private final CanalProperties.MessageProcessorConfig messageProcessorConfig;

    private final List<CanalMessageHandler> canalMessageHandlers;
    private final List<CanalMessageHandlerAdapter> canalMessageHandlerAdapters;
    private final Map<String, List<CanalMessageHandlerAdapter>> databaseTableCanalMessageProcessorAdapterMap;

    private final CanalMessageFailureProcessor canalMessageFailureProcessor;

    // 线程池配置
    private final ExecutorService executorService;
    // 对象池配置
    private final CanalMessagePool canalMessagePool;

    public ParallelCanalMessageProcessor(CanalProperties canalProperties, List<CanalMessageHandler> canalMessageHandlers) {
        this(canalProperties, canalMessageHandlers, new DefaultCanalMessageFailureProcessor());
    }

    public ParallelCanalMessageProcessor(CanalProperties canalProperties, List<CanalMessageHandler> canalMessageHandlers, CanalMessageFailureProcessor canalMessageFailureProcessor) {
        if (canalProperties == null) {
            throw new CanalMessageProcessorException("CanalProperties cannot be null");
        } else {
            if (canalProperties.getClients() == null || canalProperties.getClients().isEmpty()) {
                throw new CanalMessageProcessorException("simple-canal.clients cannot be empty, please configure at least one client");
            }
            if (canalProperties.getMessageProcessor() == null) {
                throw new CanalMessageProcessorException("simple-canal.message-processor cannot be null");
            }
        }
        if (canalMessageHandlers == null || canalMessageHandlers.isEmpty()) {
            throw new CanalMessageProcessorException("CanalMessageHandlers cannot be empty");
        }
        if (canalMessageFailureProcessor == null) {
            throw new CanalMessageProcessorException("CanalMessageFailureProcessor cannot be null");
        }

        this.messageProcessorConfig = canalProperties.getMessageProcessor();
        this.canalMessageFailureProcessor = canalMessageFailureProcessor;

        this.canalMessageHandlers = canalMessageHandlers;
        this.canalMessageHandlerAdapters = this.canalMessageHandlers.stream().map(canalMessageHandler -> new CanalMessageHandlerAdapter(canalMessageHandler)).toList();
        this.databaseTableCanalMessageProcessorAdapterMap = this.canalMessageHandlerAdapters.stream().collect(Collectors.groupingByConcurrent(CanalMessageHandlerAdapter::getDatabaseTableName));
        this.canalMessageHandlerAdapters.forEach(canalMessageHandlerAdapter ->
                log.info("{} registered successfully: databaseTableName={}, entity={}",
                        canalMessageHandlerAdapter.getCanalMessageHandler().getClass().getName(),
                        canalMessageHandlerAdapter.getDatabaseTableName(),
                        canalMessageHandlerAdapter.getEntityClass().getName())
        );

        // 创建线程池
        int poolSize = databaseTableCanalMessageProcessorAdapterMap.size();
        this.executorService = new ThreadPoolExecutor(
                poolSize,
                poolSize,
                0L,
                TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<>(),
                new ParallelTableProcessThreadFactory(),
                new ThreadPoolExecutor.CallerRunsPolicy() // 队列满时由调用线程执行
        );

        // 创建对象池
        int totalBatchSize = 0;
        for (CanalProperties.CanalConfig canalConfig : canalProperties.getClients().values()) {
            totalBatchSize += canalConfig.getBatchSize();
        }
        this.canalMessagePool = new CanalMessagePool(totalBatchSize);

        log.info("ParallelCanalMessageProcessor initialized with thread pool={}", poolSize);
    }

    @Override
    public void processMessage(Message message) {
        List<CanalMessage> canalMessages = parseEntries(message.getEntries());

        if (canalMessages.isEmpty()) {
            log.debug("No canal messages to process");
            return;
        }

        // 按表分组
        Map<String, List<CanalMessage>> databaseTableCanalMessageMap = canalMessages.stream()
                .collect(Collectors.groupingBy(e -> e.getDatabase() + "." + e.getTable()));

        // 为每个表创建处理任务
        List<CompletableFuture<Void>> completableFutures = new ArrayList<>();
        databaseTableCanalMessageMap.forEach((databaseTableName, messages) -> {
            // 为每个表提交处理任务
            CompletableFuture<Void> completableFuture = CompletableFuture.supplyAsync(() -> {
                databaseTableProcessTask(databaseTableName, messages);
                return null;
            }, executorService);
            completableFutures.add(completableFuture);
        });

        // 等待所有表处理完成
        try {
            CompletableFuture.allOf(completableFutures.toArray(new CompletableFuture[0])).get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CanalMessageProcessorException("Parallel processing interrupted", e);
        } catch (ExecutionException e) {
            throw new CanalMessageProcessorException("Parallel processing failed", e);
        } finally {
            canalMessagePool.returnObject(canalMessages);
            log.debug("CanalMessagePool refund object size = {}", canalMessages);
        }
    }

    /**
     * 处理单个表的所有消息
     */
    private void databaseTableProcessTask(String databaseTableName, List<CanalMessage> messages) {
        log.debug("Processing messages for databaseTableName: {}, count={}", databaseTableName, messages.size());

        List<CanalMessageHandlerAdapter> canalMessageHandlerAdapters = databaseTableCanalMessageProcessorAdapterMap.get(databaseTableName);
        if (canalMessageHandlerAdapters == null || canalMessageHandlerAdapters.isEmpty()) {
            log.error("CanalMessageHandler does not exist: databaseTableName={}", databaseTableName);
            return;
        }

        // 为每个处理器顺序处理消息
        canalMessageHandlerAdapters.forEach(canalMessageHandlerAdapter ->
                processWithRetry(canalMessageHandlerAdapter, messages)
        );
    }

    /**
     * 带重试的消息处理
     */
    private void processWithRetry(CanalMessageHandlerAdapter canalMessageHandlerAdapter, List<CanalMessage> messages) {
        for (CanalMessage message : messages) {
            int retryCount = 0;
            Throwable throwable = null;
            while (retryCount < messageProcessorConfig.getRetryCount()) {
                try {
                    canalMessageHandlerAdapter.process(message);
                    break;
                } catch (Throwable t) {
                    retryCount++;
                    throwable = t;
                    log.warn("{} process messages failed: databaseTableName={}, retry count: {}",
                            canalMessageHandlerAdapter.getCanalMessageHandler().getClass().getName(),
                            canalMessageHandlerAdapter.getDatabaseTableName(),
                            retryCount, t);
                }
            }
            // 重试次数用尽，记录错误
            if (retryCount == messageProcessorConfig.getRetryCount()) {
                canalMessageFailureProcessor.processFailure(canalMessageHandlerAdapter.getCanalMessageHandler(), message, throwable);
            }
        }
    }

    /**
     * 解析Canal条目为CanalMessage列表
     */
    private List<CanalMessage> parseEntries(List<CanalEntry.Entry> entries) {
        List<CanalMessage> canalMessages = new ArrayList<>();

        for (CanalEntry.Entry entry : entries) {
            if (CanalEntry.EntryType.TRANSACTIONBEGIN.equals(entry.getEntryType())
                    || CanalEntry.EntryType.TRANSACTIONEND.equals(entry.getEntryType())) {
                continue;
            }

            if (CanalEntry.EntryType.ROWDATA.equals(entry.getEntryType())) {
                try {
                    CanalEntry.RowChange rowChange = CanalEntry.RowChange.parseFrom(entry.getStoreValue());
                    CanalEntry.EventType eventType = rowChange.getEventType();

                    // 组装行数据
                    for (CanalEntry.RowData rowData : rowChange.getRowDatasList()) {
                        CanalMessage canalMessage = buildCanalMessage(entry, eventType, rowData);
                        if (canalMessage != null) {
                            canalMessages.add(canalMessage);
                        }
                    }
                } catch (Exception e) {
                    log.error("Parse canal entry error", e);
                    throw new CanalMessageProcessorException("Failed to parse canal entry", e);
                }
            }
        }

        return canalMessages;
    }

    /**
     * 构建CanalMessage对象
     */
    private CanalMessage buildCanalMessage(CanalEntry.Entry entry, CanalEntry.EventType eventType, CanalEntry.RowData rowData) throws Exception {
        CanalMessage canalMessage = null;
        switch (eventType) {
            case INSERT -> {
                canalMessage = canalMessagePool.borrowObject();
                canalMessage.setDatabase(entry.getHeader().getSchemaName());
                canalMessage.setTable(entry.getHeader().getTableName());
                canalMessage.setExecuteTime(entry.getHeader().getExecuteTime());
                canalMessage.setCanalMessageType(CanalMessageType.INSERT);
                canalMessage.setAfterColumnMap(rowData.getAfterColumnsList());
            }
            case UPDATE -> {
                canalMessage = canalMessagePool.borrowObject();
                canalMessage.setDatabase(entry.getHeader().getSchemaName());
                canalMessage.setTable(entry.getHeader().getTableName());
                canalMessage.setExecuteTime(entry.getHeader().getExecuteTime());
                canalMessage.setCanalMessageType(CanalMessageType.UPDATE);
                canalMessage.setBeforeColumnMap(rowData.getBeforeColumnsList());
                canalMessage.setAfterColumnMap(rowData.getAfterColumnsList());
            }
            case DELETE -> {
                canalMessage = canalMessagePool.borrowObject();
                canalMessage.setDatabase(entry.getHeader().getSchemaName());
                canalMessage.setTable(entry.getHeader().getTableName());
                canalMessage.setExecuteTime(entry.getHeader().getExecuteTime());
                canalMessage.setCanalMessageType(CanalMessageType.DELETE);
                canalMessage.setBeforeColumnMap(rowData.getBeforeColumnsList());
            }
        }
        return canalMessage;
    }


    /**
     * 关闭线程池
     */
    @Override
    public void destroy() {
        log.info("ParallelCanalMessageProcessor thread pool shutting down...");
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(5, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
        log.info("ParallelCanalMessageProcessor thread pool shutdown completed");
    }

    /**
     * 并行表处理线程工厂
     * 为每个表的Canal消息创建专用处理线程，确保不同表的消息可以并行处理
     */
    private static class ParallelTableProcessThreadFactory implements ThreadFactory {
        private final AtomicInteger threadNumber = new AtomicInteger(1);
        private final String namePrefix = "parallel-table-processor-";

        @Override
        public Thread newThread(Runnable runnable) {
            Thread thread = new Thread(runnable, namePrefix + threadNumber.getAndIncrement());
            thread.setDaemon(false);
            thread.setPriority(Thread.NORM_PRIORITY);
            return thread;
        }
    }

    // Getter方法
    public CanalProperties.MessageProcessorConfig getMessageProcessorConfig() {
        return messageProcessorConfig;
    }

    public List<CanalMessageHandler> getCanalMessageHandlers() {
        return canalMessageHandlers;
    }

    public List<CanalMessageHandlerAdapter> getCanalMessageHandlerAdapters() {
        return canalMessageHandlerAdapters;
    }

    public Map<String, List<CanalMessageHandlerAdapter>> getDatabaseTableCanalMessageProcessorAdapterMap() {
        return databaseTableCanalMessageProcessorAdapterMap;
    }

    public CanalMessageFailureProcessor getCanalMessageFailureProcessor() {
        return canalMessageFailureProcessor;
    }

    public ExecutorService getExecutorService() {
        return executorService;
    }

    public CanalMessagePool getCanalMessagePool() {
        return canalMessagePool;
    }
}