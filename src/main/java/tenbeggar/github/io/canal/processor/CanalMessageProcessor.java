package tenbeggar.github.io.canal.processor;

import com.alibaba.otter.canal.protocol.Message;

public interface CanalMessageProcessor extends AutoCloseable {

    void processMessage(Message message) throws Throwable;

    @Override
    default void close() {
    }
}
