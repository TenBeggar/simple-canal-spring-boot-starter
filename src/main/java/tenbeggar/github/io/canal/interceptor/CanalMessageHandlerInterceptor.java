package tenbeggar.github.io.canal.interceptor;

import tenbeggar.github.io.canal.handler.CanalMessageContext;
import tenbeggar.github.io.canal.utils.CanalMessage;

public interface CanalMessageHandlerInterceptor {

    default boolean preHandle(CanalMessage canalMessage, CanalMessageContext canalMessageContext) {
        return true;
    }

    default void postHandle(CanalMessage canalMessage, CanalMessageContext canalMessageContext) {
    }

    default void onError(CanalMessage canalMessage, CanalMessageContext canalMessageContext, Throwable error) {
    }
}
