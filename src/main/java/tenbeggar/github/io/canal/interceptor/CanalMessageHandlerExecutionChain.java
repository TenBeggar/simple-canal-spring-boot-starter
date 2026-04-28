package tenbeggar.github.io.canal.interceptor;

import tenbeggar.github.io.canal.handler.CanalMessageContext;
import tenbeggar.github.io.canal.utils.CanalMessage;

import java.util.List;

public class CanalMessageHandlerExecutionChain {

    private final List<CanalMessageHandlerInterceptorRegistration> canalMessageHandlerInterceptorRegistrations;
    private final CanalMessageHandlerInterceptorRegistry canalMessageHandlerInterceptorRegistry;

    public CanalMessageHandlerExecutionChain(CanalMessageHandlerInterceptorRegistry canalMessageHandlerInterceptorRegistry) {
        canalMessageHandlerInterceptorRegistry.sort();
        this.canalMessageHandlerInterceptorRegistry = canalMessageHandlerInterceptorRegistry;
        this.canalMessageHandlerInterceptorRegistrations = canalMessageHandlerInterceptorRegistry.getCanalMessageHandlerInterceptorRegistrations();
    }

    public boolean applyPreHandle(CanalMessage canalMessage, CanalMessageContext canalMessageContext) {
        String canalClientName = canalMessageContext.canalClientName();
        String databaseTableName = canalMessageContext.databaseTableName();
        for (CanalMessageHandlerInterceptorRegistration canalMessageHandlerInterceptorRegistration : this.canalMessageHandlerInterceptorRegistrations) {
            if (!canalMessageHandlerInterceptorRegistration.matches(canalClientName, databaseTableName)) {
                return false;
            }
            if (!canalMessageHandlerInterceptorRegistration.getCanalMessageHandlerInterceptor().preHandle(canalMessage, canalMessageContext)) {
                return false;
            }
        }
        return true;
    }

    public void applyPostHandle(CanalMessage canalMessage, CanalMessageContext canalMessageContext) {
        String canalClientName = canalMessageContext.canalClientName();
        String databaseTableName = canalMessageContext.databaseTableName();
        for (CanalMessageHandlerInterceptorRegistration canalMessageHandlerInterceptorRegistration : this.canalMessageHandlerInterceptorRegistrations) {
            if (!canalMessageHandlerInterceptorRegistration.matches(canalClientName, databaseTableName)) {
                return;
            }
            canalMessageHandlerInterceptorRegistration.getCanalMessageHandlerInterceptor().postHandle(canalMessage, canalMessageContext);
        }
    }

    public void applyOnError(CanalMessage canalMessage, CanalMessageContext canalMessageContext, Throwable error) {
        String canalClientName = canalMessageContext.canalClientName();
        String databaseTableName = canalMessageContext.databaseTableName();
        for (CanalMessageHandlerInterceptorRegistration canalMessageHandlerInterceptorRegistration : this.canalMessageHandlerInterceptorRegistrations) {
            if (!canalMessageHandlerInterceptorRegistration.matches(canalClientName, databaseTableName)) {
                return;
            }
            canalMessageHandlerInterceptorRegistration.getCanalMessageHandlerInterceptor().onError(canalMessage, canalMessageContext, error);
        }
    }

    public CanalMessageHandlerInterceptorRegistry getCanalMessageHandlerInterceptorRegistry() {
        return canalMessageHandlerInterceptorRegistry;
    }
}
