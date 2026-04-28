package tenbeggar.github.io.canal.utils;

import com.alibaba.otter.canal.protocol.CanalEntry;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class CanalMessage {

    /**
     * Database名
     */
    private String database;
    /**
     * 表名
     */
    private String table;
    /**
     * 事件类型
     */
    private CanalMessageType canalMessageType;
    /**
     * 执行时间
     */
    private Long executeTime;
    /**
     * 变更前的列
     */
    private Map<String, String> beforeColumnMap;
    /**
     * 变更后的列
     */
    private Map<String, String> afterColumnMap;

    public CanalMessage() {
    }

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
