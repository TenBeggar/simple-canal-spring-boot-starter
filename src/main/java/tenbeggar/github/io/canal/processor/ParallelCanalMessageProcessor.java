package tenbeggar.github.io.canal.processor;

import com.alibaba.otter.canal.protocol.CanalEntry;
import com.alibaba.otter.canal.protocol.Message;
import jakarta.annotation.Nonnull;
import org.springframework.core.convert.ConversionService;
import org.springframework.util.CollectionUtils;
import tenbeggar.github.io.canal.config.CanalClientProperties;
import tenbeggar.github.io.canal.handler.CanalMessageHandler;
import tenbeggar.github.io.canal.handler.CanalMessageHandlerAdapter;
import tenbeggar.github.io.canal.interceptor.CanalMessageHandlerExecutionChain;
import tenbeggar.github.io.canal.interceptor.CanalMessageHandlerInterceptorRegistry;
import tenbeggar.github.io.canal.utils.CanalMessage;
import tenbeggar.github.io.canal.utils.CanalMessagePool;
import tenbeggar.github.io.canal.utils.CanalMessageType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * 并行处理 Canal 消息的处理器
 * <p>
 * 核心策略：
 * <ul>
 *     <li>不同表的消息可以并行处理，互不阻塞</li>
 *     <li>同一表的消息保持顺序处理，确保数据一致性</li>
 *     <li>使用对象池复用 CanalMessage 对象，减少 GC 压力</li>
 * </ul>
 * </p>
 *
 * @author TenBeggar
 * @since 1.0.0
 */
public class ParallelCanalMessageProcessor implements CanalMessageProcessor {

    private final Logger log = LoggerFactory.getLogger(ParallelCanalMessageProcessor.class);

    /**
     * Canal 客户端配置
     */
    private final CanalClientProperties canalClientProperties;

    /**
     * Canal 消息处理器列表
     */
    private final List<CanalMessageHandler> canalMessageHandlers;

    /**
     * 拦截器注册表
     */
    private final CanalMessageHandlerInterceptorRegistry canalMessageHandlerInterceptorRegistry;

    /**
     * 拦截器执行链
     */
    private final CanalMessageHandlerExecutionChain canalMessageHandlerExecutionChain;

    /**
     * 类型转换服务
     */
    private final ConversionService conversionService;

    /**
     * 消息处理器适配器列表
     */
    private final List<CanalMessageHandlerAdapter> canalMessageHandlerAdapters;

    /**
     * 按数据库表名分组的处理器适配器映射
     */
    private final Map<String, List<CanalMessageHandlerAdapter>> databaseTableCanalMessageProcessorAdapterMap;

    /**
     * 并行处理的线程池，每个表分配一个线程
     */
    private final ExecutorService executorService;

    /**
     * CanalMessage 对象池
     */
    private final CanalMessagePool canalMessagePool;

    /**
     * 构造并行消息处理器
     *
     * @param canalClientProperties                  Canal 客户端配置
     * @param canalMessageHandlers                   消息处理器列表
     * @param canalMessageHandlerInterceptorRegistry 拦截器注册表
     * @param conversionService                      类型转换服务
     */
    public ParallelCanalMessageProcessor(CanalClientProperties canalClientProperties, List<CanalMessageHandler> canalMessageHandlers, CanalMessageHandlerInterceptorRegistry canalMessageHandlerInterceptorRegistry, ConversionService conversionService) {
        if (canalClientProperties == null) {
            throw new CanalMessageProcessorException("simple-canal.clients cannot be empty, please configure at least one client");
        }
        if (CollectionUtils.isEmpty(canalMessageHandlers)) {
            throw new CanalMessageProcessorException("CanalMessageHandlers cannot be empty");
        }

        this.canalClientProperties = canalClientProperties;
        this.canalMessageHandlers = canalMessageHandlers;
        this.canalMessageHandlerInterceptorRegistry = canalMessageHandlerInterceptorRegistry;
        this.canalMessageHandlerExecutionChain = new CanalMessageHandlerExecutionChain(canalMessageHandlerInterceptorRegistry);
        this.conversionService = conversionService;

        this.canalMessageHandlerAdapters = this.canalMessageHandlers.stream().map(canalMessageHandler -> new CanalMessageHandlerAdapter(canalMessageHandler, canalMessageHandlerExecutionChain, conversionService)).toList();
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
        this.canalMessagePool = new CanalMessagePool(canalClientProperties.getBatchSize());

        log.info("ParallelCanalMessageProcessor initialized with thread pool={}", poolSize);
    }

    /**
     * 处理来自 Canal 服务器的消息
     * <p>
     * 解析消息条目，按数据库表名分组，然后为每个表提交独立的处理任务，
     * 等待所有任务完成后归还对象到对象池
     * </p>
     *
     * @param message Canal 原始消息
     */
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
        } catch (ExecutionException e) {
            throw new CanalMessageProcessorException("Parallel processing failed", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CanalMessageProcessorException("Parallel processing interrupted", e);
        } finally {
            canalMessagePool.returnObject(canalMessages);
            log.debug("CanalMessagePool refund object size = {}", canalMessages);
        }
    }

    /**
     * 处理单个表的所有消息
     * <p>
     * 为指定表的所有消息顺序执行处理器，确保同一表的消息顺序处理
     * </p>
     *
     * @param databaseTableName 数据库表名
     * @param canalMessages     该表的所有待处理消息
     */
    private void databaseTableProcessTask(String databaseTableName, List<CanalMessage> canalMessages) {
        log.debug("Processing messages for databaseTableName: {}, count={}", databaseTableName, canalMessages.size());

        List<CanalMessageHandlerAdapter> canalMessageHandlerAdapters = databaseTableCanalMessageProcessorAdapterMap.get(databaseTableName);
        if (CollectionUtils.isEmpty(canalMessageHandlerAdapters)) {
            log.error("CanalMessageHandler does not exist: databaseTableName={}", databaseTableName);
            return;
        }

        // 为每个处理器顺序处理消息
        canalMessageHandlerAdapters.forEach(canalMessageHandlerAdapter ->
                canalMessages.forEach(canalMessageHandlerAdapter::process)
        );
    }

    /**
     * 解析 Canal 条目为 CanalMessage 列表
     * <p>
     * 跳过事务开始和结束条目，只处理行数据变更
     * </p>
     *
     * @param entries Canal 原始条目列表
     * @return 解析后的 CanalMessage 列表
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
                    throw new CanalMessageProcessorException("Parse canal entry error", e);
                }
            }
        }

        return canalMessages;
    }

    /**
     * 从原始数据构建 CanalMessage 对象
     * <p>
     * 从对象池获取一个空对象，然后填充数据库、表名、事件类型和列数据
     * </p>
     *
     * @param entry     Canal 条目
     * @param eventType 事件类型
     * @param rowData   行数据
     * @return 构建好的 CanalMessage 对象
     * @throws Exception 对象池获取异常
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
     * 关闭处理器，释放资源
     * <p>
     * 优雅关闭线程池，等待任务完成或超时后强制关闭
     * </p>
     */
    @Override
    public void close() {
        log.info("ParallelCanalMessageProcessor thread pool shutting down...");
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(30 * 1000, TimeUnit.MILLISECONDS)) {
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
     * <p>
     * 为每个表的 Canal 消息创建专用处理线程，确保不同表的消息可以并行处理
     * </p>
     */
    private static class ParallelTableProcessThreadFactory implements ThreadFactory {
        private final AtomicInteger threadNumber = new AtomicInteger(1);
        private final String namePrefix = "parallel-table-processor-";

        @Override
        public Thread newThread(@Nonnull Runnable runnable) {
            Thread thread = new Thread(runnable, namePrefix + threadNumber.getAndIncrement());
            thread.setDaemon(true);
            thread.setPriority(Thread.NORM_PRIORITY);
            return thread;
        }
    }

    public CanalClientProperties getCanalClientConfig() {
        return canalClientProperties;
    }

    public List<CanalMessageHandler> getCanalMessageHandlers() {
        return canalMessageHandlers;
    }

    public CanalMessageHandlerInterceptorRegistry getCanalMessageHandlerInterceptorRegistry() {
        return canalMessageHandlerInterceptorRegistry;
    }

    public CanalMessageHandlerExecutionChain getCanalMessageHandlerExecutionChain() {
        return canalMessageHandlerExecutionChain;
    }

    public ConversionService getConversionService() {
        return conversionService;
    }

    public List<CanalMessageHandlerAdapter> getCanalMessageHandlerAdapters() {
        return canalMessageHandlerAdapters;
    }

    public Map<String, List<CanalMessageHandlerAdapter>> getDatabaseTableCanalMessageProcessorAdapterMap() {
        return databaseTableCanalMessageProcessorAdapterMap;
    }

    public ExecutorService getExecutorService() {
        return executorService;
    }

    public CanalMessagePool getCanalMessagePool() {
        return canalMessagePool;
    }
}