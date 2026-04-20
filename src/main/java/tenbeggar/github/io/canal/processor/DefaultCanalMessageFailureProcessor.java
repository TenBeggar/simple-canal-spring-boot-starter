package tenbeggar.github.io.canal.processor;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import tenbeggar.github.io.canal.handler.CanalMessageHandler;
import tenbeggar.github.io.canal.utils.CanalMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DefaultCanalMessageFailureProcessor implements CanalMessageFailureProcessor {

    private final Logger log = LoggerFactory.getLogger(DefaultCanalMessageFailureProcessor.class);
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void processFailure(CanalMessageHandler canalMessageHandler, CanalMessage canalMessage, Throwable throwable) {
        try {
            log.error("{} execution failed canalMessages={}",
                    canalMessageHandler.getClass().getName(),
                    objectMapper.writeValueAsString(canalMessage),
                    throwable);
        } catch (JsonProcessingException e) {
            throw new CanalMessageProcessorException("default canal message processing failed", e);
        }
    }
}
