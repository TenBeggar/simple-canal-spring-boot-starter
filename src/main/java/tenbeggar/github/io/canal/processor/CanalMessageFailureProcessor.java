package tenbeggar.github.io.canal.processor;

import tenbeggar.github.io.canal.handler.CanalMessageHandler;
import tenbeggar.github.io.canal.utils.CanalMessage;

public interface CanalMessageFailureProcessor {

    void processFailure(CanalMessageHandler canalMessageHandler, CanalMessage canalMessage, Throwable throwable);
}
