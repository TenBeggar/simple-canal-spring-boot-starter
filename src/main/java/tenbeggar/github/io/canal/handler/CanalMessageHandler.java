package tenbeggar.github.io.canal.handler;

import tenbeggar.github.io.canal.utils.CanalMessageType;

public interface CanalMessageHandler<T> {

    void process(CanalMessageType canalMessageType, T beforeEntity, T afterEntity);
}
