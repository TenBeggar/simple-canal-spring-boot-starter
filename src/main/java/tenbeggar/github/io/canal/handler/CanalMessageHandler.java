package tenbeggar.github.io.canal.handler;

import tenbeggar.github.io.canal.utils.CanalMessage;

/**
 * Canal 消息处理器接口
 * <p>
 * 用户实现此接口来处理数据库变更数据，
 * 建议使用 {@link SimpleCanalMessageHandler} 获得更便捷的分类型处理能力
 * </p>
 *
 * @param <T> 对应的实体类型
 * @author TenBeggar
 * @since 1.0.0
 */
public interface CanalMessageHandler<T> {

    /**
     * 处理 Canal 消息
     *
     * @param canalMessage        Canal 消息，包含变更前后的数据
     * @param canalMessageContext 消息上下文，包含实体信息、转换服务等
     * @throws Exception 处理异常
     */
    void process(CanalMessage canalMessage, CanalMessageContext<T> canalMessageContext) throws Exception;
}
