package tenbeggar.github.io.canal.handler;

public class CanalMessageHandlerException extends RuntimeException {

    public CanalMessageHandlerException(String message) {
        super(message);
    }

    public CanalMessageHandlerException(String message, Throwable cause) {
        super(message, cause);
    }
}
