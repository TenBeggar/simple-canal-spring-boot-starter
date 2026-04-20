package tenbeggar.github.io.canal.processor;

import com.alibaba.otter.canal.protocol.Message;

public interface CanalMessageProcessor {

    void processMessage(Message message) throws Exception;
}
