package tenbeggar.github.io.canal.interceptor;

import tenbeggar.github.io.canal.handler.CanalMessageContext;
import tenbeggar.github.io.canal.utils.CanalMessage;

import java.util.List;

/**
 * Canal 消息处理器拦截器执行链
 * <p>
 * 管理拦截器的执行流程，按注册顺序依次调用匹配的拦截器。
 * 拦截器通过 {@link CanalMessageHandlerInterceptorRegistration} 进行注册，
 * 支持按 Canal 客户端名称和数据库表名进行匹配过滤。
 * </p>
 *
 * @author TenBeggar
 * @since 2.0.0
 */
public class CanalMessageHandlerExecutionChain {

    private final List<CanalMessageHandlerInterceptorRegistration> canalMessageHandlerInterceptorRegistrations;
    private final CanalMessageHandlerInterceptorRegistry canalMessageHandlerInterceptorRegistry;

    public CanalMessageHandlerExecutionChain(CanalMessageHandlerInterceptorRegistry canalMessageHandlerInterceptorRegistry) {
        canalMessageHandlerInterceptorRegistry.sort();
        this.canalMessageHandlerInterceptorRegistry = canalMessageHandlerInterceptorRegistry;
        this.canalMessageHandlerInterceptorRegistrations = canalMessageHandlerInterceptorRegistry.getCanalMessageHandlerInterceptorRegistrations();
    }

    /**
     * 执行前置拦截处理
     * <p>
     * 遍历所有注册的拦截器，对匹配的拦截器依次调用 {@link CanalMessageHandlerInterceptor#preHandle}。
     * 如果任一拦截器返回 {@code false}，则中断后续处理。
     * </p>
     *
     * @param canalMessage         Canal 消息
     * @param canalMessageContext  消息上下文
     * @return {@code true} 继续处理，{@code false} 中断
     */
    public boolean applyPreHandle(CanalMessage canalMessage, CanalMessageContext canalMessageContext) {
        String canalClientName = canalMessageContext.canalClientName();
        String databaseTableName = canalMessageContext.databaseTableName();
        for (CanalMessageHandlerInterceptorRegistration canalMessageHandlerInterceptorRegistration : canalMessageHandlerInterceptorRegistrations) {
            if (canalMessageHandlerInterceptorRegistration.matches(canalClientName, databaseTableName)) {
                if (!canalMessageHandlerInterceptorRegistration.getCanalMessageHandlerInterceptor().preHandle(canalMessage, canalMessageContext)) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * 执行后置拦截处理
     * <p>
     * 遍历所有注册的拦截器，对匹配的拦截器依次调用 {@link CanalMessageHandlerInterceptor#postHandle}
     * </p>
     *
     * @param canalMessage         Canal 消息
     * @param canalMessageContext  消息上下文
     */
    public void applyPostHandle(CanalMessage canalMessage, CanalMessageContext canalMessageContext) {
        String canalClientName = canalMessageContext.canalClientName();
        String databaseTableName = canalMessageContext.databaseTableName();
        for (CanalMessageHandlerInterceptorRegistration canalMessageHandlerInterceptorRegistration : canalMessageHandlerInterceptorRegistrations) {
            if (canalMessageHandlerInterceptorRegistration.matches(canalClientName, databaseTableName)) {
                canalMessageHandlerInterceptorRegistration.getCanalMessageHandlerInterceptor().postHandle(canalMessage, canalMessageContext);
            }
        }
    }

    /**
     * 执行异常拦截处理
     * <p>
     * 遍历所有注册的拦截器，对匹配的拦截器依次调用 {@link CanalMessageHandlerInterceptor#onError}
     * </p>
     *
     * @param canalMessage         Canal 消息
     * @param canalMessageContext  消息上下文
     * @param error                处理过程中抛出的异常
     */
    public void applyOnError(CanalMessage canalMessage, CanalMessageContext canalMessageContext, Throwable error) {
        String canalClientName = canalMessageContext.canalClientName();
        String databaseTableName = canalMessageContext.databaseTableName();
        for (CanalMessageHandlerInterceptorRegistration canalMessageHandlerInterceptorRegistration : canalMessageHandlerInterceptorRegistrations) {
            if (canalMessageHandlerInterceptorRegistration.matches(canalClientName, databaseTableName)) {
                canalMessageHandlerInterceptorRegistration.getCanalMessageHandlerInterceptor().onError(canalMessage, canalMessageContext, error);
            }
        }
    }

    public CanalMessageHandlerInterceptorRegistry getCanalMessageHandlerInterceptorRegistry() {
        return canalMessageHandlerInterceptorRegistry;
    }
}
