package tenbeggar.github.io.canal.processor;

public class CanalMessageProcessorException extends RuntimeException {

    public CanalMessageProcessorException(String message) {
        super(message);
    }

    public CanalMessageProcessorException(String message, Throwable cause) {
        super(message, cause);
    }
}
