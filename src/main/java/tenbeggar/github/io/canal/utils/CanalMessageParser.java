package tenbeggar.github.io.canal.utils;

import com.alibaba.otter.canal.protocol.CanalEntry;
import tenbeggar.github.io.canal.processor.CanalMessageProcessorException;

import java.util.ArrayList;
import java.util.List;

/**
 * CanalMessage 消息解析器抽象类
 * <p>
 * 负责将 Canal 原始 {@link CanalEntry.Entry} 列表解析为 {@link CanalMessage} 列表，
 * 跳过事务开始和结束条目，只处理行数据变更。子类通过实现 {@link #newObject()} 方法
 * 提供对象创建策略，例如从对象池获取对象。
 * </p>
 *
 * @author TenBeggar
 * @since 2.0.1
 */
public abstract class CanalMessageParser {

    /**
     * 解析 Canal 条目为 CanalMessage 列表
     * <p>
     * 跳过事务开始和结束条目，只处理行数据变更
     * </p>
     *
     * @param entries Canal 原始条目列表
     * @return 解析后的 CanalMessage 列表
     */
    public List<CanalMessage> parseEntries(List<CanalEntry.Entry> entries) {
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
    public CanalMessage buildCanalMessage(CanalEntry.Entry entry, CanalEntry.EventType eventType, CanalEntry.RowData rowData) throws Exception {
        CanalMessage canalMessage = null;
        switch (eventType) {
            case INSERT -> {
                canalMessage = newObject();
                canalMessage.setDatabase(entry.getHeader().getSchemaName());
                canalMessage.setTable(entry.getHeader().getTableName());
                canalMessage.setExecuteTime(entry.getHeader().getExecuteTime());
                canalMessage.setCanalMessageType(CanalMessageType.INSERT);
                canalMessage.setAfterColumnMap(rowData.getAfterColumnsList());
            }
            case UPDATE -> {
                canalMessage = newObject();
                canalMessage.setDatabase(entry.getHeader().getSchemaName());
                canalMessage.setTable(entry.getHeader().getTableName());
                canalMessage.setExecuteTime(entry.getHeader().getExecuteTime());
                canalMessage.setCanalMessageType(CanalMessageType.UPDATE);
                canalMessage.setBeforeColumnMap(rowData.getBeforeColumnsList());
                canalMessage.setAfterColumnMap(rowData.getAfterColumnsList());
            }
            case DELETE -> {
                canalMessage = newObject();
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
     * 创建新的 CanalMessage 对象
     * <p>
     * 子类实现具体的创建策略，例如从对象池借用对象
     * </p>
     *
     * @return 新的 CanalMessage 实例
     * @throws Exception 创建失败
     */
    public abstract CanalMessage newObject() throws Exception;
}
