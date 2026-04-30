package tenbeggar.github.io.canal.interceptor;

import tenbeggar.github.io.canal.handler.CanalMessageContext;
import tenbeggar.github.io.canal.utils.CanalMessage;

/**
 * Canal 消息处理器拦截器接口
 * <p>
 * 类似于 Spring MVC 的 HandlerInterceptor，允许在消息处理的前后进行自定义处理，
 * 以及处理过程中发生异常时的回调
 * </p>
 *
 * @author TenBeggar
 * @since 2.0.0
 */
public interface CanalMessageHandlerInterceptor {

    /**
     * 前置处理：在消息处理器执行之前调用
     * <p>
     * 可以用于日志记录、权限校验、消息过滤等场景
     * </p>
     *
     * @param canalMessage        Canal 消息
     * @param canalMessageContext 消息上下文
     * @return 是否继续执行后续流程，返回 false 将中断处理
     */
    default boolean preHandle(CanalMessage canalMessage, CanalMessageContext canalMessageContext) {
        return true;
    }

    /**
     * 后置处理：在消息处理器成功执行之后调用
     * <p>
     * 可以用于日志记录、资源清理、结果处理等场景
     * </p>
     *
     * @param canalMessage        Canal 消息
     * @param canalMessageContext 消息上下文
     */
    default void postHandle(CanalMessage canalMessage, CanalMessageContext canalMessageContext) {
    }

    /**
     * 异常处理：在消息处理器执行发生异常时调用
     * <p>
     * 可以用于异常日志记录、告警通知、异常恢复等场景
     * </p>
     *
     * @param canalMessage        Canal 消息
     * @param canalMessageContext 消息上下文
     * @param error               发生的异常
     */
    default void onError(CanalMessage canalMessage, CanalMessageContext canalMessageContext, Throwable error) {
    }
}
