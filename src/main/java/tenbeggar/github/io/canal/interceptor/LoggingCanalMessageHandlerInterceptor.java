package tenbeggar.github.io.canal.interceptor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tenbeggar.github.io.canal.handler.CanalMessageContext;
import tenbeggar.github.io.canal.utils.CanalMessage;

/**
 * 日志记录拦截器
 * <p>
 * 在消息处理前、处理后和发生异常时记录日志，
 * 默认使用 DEBUG 级别，异常使用 ERROR 级别
 * </p>
 *
 * @author TenBeggar
 * @since 2.0.0
 */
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
