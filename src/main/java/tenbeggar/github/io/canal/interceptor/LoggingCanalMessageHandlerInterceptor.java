package tenbeggar.github.io.canal.interceptor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tenbeggar.github.io.canal.handler.CanalMessageContext;
import tenbeggar.github.io.canal.utils.CanalMessage;

public class LoggingCanalMessageHandlerInterceptor implements CanalMessageHandlerInterceptor {

    private final Logger log = LoggerFactory.getLogger(LoggingCanalMessageHandlerInterceptor.class);

    @Override
    public boolean preHandle(CanalMessage canalMessage, CanalMessageContext canalMessageContext) {
        String canalClientName = canalMessageContext.canalClientName();
        String canalMessageHandlerPath = canalMessageContext.canalMessageHandler().getClass().getName();
        log.debug("CanalClient({}): {} preHandle canalMessage = {}", canalClientName, canalMessageHandlerPath, canalMessage);
        return true;
    }

    @Override
    public void postHandle(CanalMessage canalMessage, CanalMessageContext canalMessageContext) {
        String canalClientName = canalMessageContext.canalClientName();
        String canalMessageHandlerPath = canalMessageContext.canalMessageHandler().getClass().getName();
        log.debug("CanalClient({}): {} postHandle canalMessage = {}", canalClientName, canalMessageHandlerPath, canalMessage);
    }

    @Override
    public void onError(CanalMessage canalMessage, CanalMessageContext canalMessageContext, Throwable error) {
        String canalClientName = canalMessageContext.canalClientName();
        String canalMessageHandlerPath = canalMessageContext.canalMessageHandler().getClass().getName();
        log.error("CanalClient({}): {} onError canalMessage = {}", canalClientName, canalMessageHandlerPath, canalMessage, error);
    }
}
