package tenbeggar.github.io.canal.utils;

import com.alibaba.otter.canal.protocol.CanalEntry;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Canal 消息对象
 * <p>
 * 封装从 Canal 服务器获取的数据变更信息，包括：
 * <ul>
 *     <li>数据库名和表名</li>
 *     <li>变更类型（INSERT/UPDATE/DELETE）</li>
 *     <li>变更前后的列数据</li>
 *     <li>执行时间</li>
 * </ul>
 * </p>
 *
 * @author TenBeggar
 * @since 1.0.0
 */
public class CanalMessage {

    /**
     * 数据库名
     */
    private String database;

    /**
     * 表名
     */
    private String table;

    /**
     * 变更事件类型（INSERT/UPDATE/DELETE）
     */
    private CanalMessageType canalMessageType;

    /**
     * 执行时间戳（毫秒）
     */
    private Long executeTime;

    /**
     * 变更前的列数据（字段名 -> 值）
     */
    private Map<String, String> beforeColumnMap;

    /**
     * 变更后的列数据（字段名 -> 值）
     */
    private Map<String, String> afterColumnMap;

    /**
     * 默认构造函数
     */
    public CanalMessage() {
    }

    /**
     * 清空对象数据，用于对象池复用
     */
    public void clear() {
        this.database = null;
        this.table = null;
        this.canalMessageType = null;
        this.executeTime = null;
        this.beforeColumnMap = null;
        this.afterColumnMap = null;
    }

    public String getDatabase() {
        return database;
    }

    public void setDatabase(String database) {
        this.database = database;
    }

    public String getTable() {
        return table;
    }

    public void setTable(String table) {
        this.table = table;
    }

    public CanalMessageType getCanalMessageType() {
        return canalMessageType;
    }

    public void setCanalMessageType(CanalMessageType canalMessageType) {
        this.canalMessageType = canalMessageType;
    }

    public Long getExecuteTime() {
        return executeTime;
    }

    public void setExecuteTime(Long executeTime) {
        this.executeTime = executeTime;
    }

    public Map<String, String> getBeforeColumnMap() {
        return beforeColumnMap;
    }

    public void setBeforeColumnMap(Map<String, String> beforeColumnMap) {
        this.beforeColumnMap = beforeColumnMap;
    }

    public void setBeforeColumnMap(final List<CanalEntry.Column> beforeColumns) {
        this.beforeColumnMap = beforeColumns.stream().collect(Collectors.toMap(
                CanalEntry.Column::getName, CanalEntry.Column::getValue
        ));
    }

    public Map<String, String> getAfterColumnMap() {
        return afterColumnMap;
    }

    public void setAfterColumnMap(Map<String, String> afterColumnMap) {
        this.afterColumnMap = afterColumnMap;
    }

    public void setAfterColumnMap(final List<CanalEntry.Column> afterColumns) {
        this.afterColumnMap = afterColumns.stream().collect(Collectors.toMap(
                CanalEntry.Column::getName, CanalEntry.Column::getValue
        ));
    }

    @Override
    public String toString() {
        return "CanalMessage{" +
                "database='" + database + '\'' +
                ", table='" + table + '\'' +
                ", canalMessageType=" + canalMessageType +
                ", executeTime=" + executeTime +
                ", beforeColumnMap=" + beforeColumnMap +
                ", afterColumnMap=" + afterColumnMap +
                '}';
    }
}
