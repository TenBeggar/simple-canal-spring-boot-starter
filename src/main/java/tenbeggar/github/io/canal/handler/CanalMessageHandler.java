package tenbeggar.github.io.canal.handler;

import tenbeggar.github.io.canal.utils.CanalMessage;

public interface CanalMessageHandler<T> {

    void process(CanalMessage canalMessage, CanalMessageContext<T> canalMessageContext) throws Throwable;
}
