package tenbeggar.github.io.canal.utils;

/**
 * Canal 消息类型枚举
 * <p>
 * 表示数据库变更的类型：新增、修改、删除
 * </p>
 *
 * @author TenBeggar
 * @since 1.0.0
 */
public enum CanalMessageType {

    /**
     * 新增（INSERT）
     */
    INSERT,

    /**
     * 修改（UPDATE）
     */
    UPDATE,

    /**
     * 删除（DELETE）
     */
    DELETE
}
