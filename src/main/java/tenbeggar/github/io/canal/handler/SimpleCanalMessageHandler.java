package tenbeggar.github.io.canal.handler;

import org.springframework.core.convert.ConversionService;
import tenbeggar.github.io.canal.utils.CanalMessage;
import tenbeggar.github.io.canal.utils.TypeVarHandle;

import java.lang.invoke.MethodHandle;
import java.util.Map;

public interface SimpleCanalMessageHandler<T> extends CanalMessageHandler<T> {

    @Override
    default void process(CanalMessage canalMessage, CanalMessageContext<T> canalMessageContext) {
        MethodHandle entityConstructor = canalMessageContext.entityConstructor();
        ConversionService conversionService = canalMessageContext.conversionService();
        Map<String, TypeVarHandle<?>> entityFieldMap = canalMessageContext.entityFieldMap();
        try {
            switch (canalMessage.getCanalMessageType()) {
                case INSERT -> {
                    T entity = (T) entityConstructor.invoke();
                    for (Map.Entry<String, TypeVarHandle<?>> entityField : entityFieldMap.entrySet()) {
                        String afterValueStr = canalMessage.getAfterColumnMap().get(entityField.getKey());
                        if (afterValueStr != null) {
                            Object afterValue = conversionService.convert(afterValueStr, entityField.getValue().getType());
                            entityField.getValue().getVarHandle().set(entity, afterValue);
                        }
                    }
                    insert(entity);
                }
                case DELETE -> {
                    T entity = (T) entityConstructor.invoke();
                    for (Map.Entry<String, TypeVarHandle<?>> entityField : entityFieldMap.entrySet()) {
                        String beforeValueStr = canalMessage.getBeforeColumnMap().get(entityField.getKey());
                        if (beforeValueStr != null) {
                            Object beforeValue = conversionService.convert(beforeValueStr, entityField.getValue().getType());
                            entityField.getValue().getVarHandle().set(entity, beforeValue);
                        }
                    }
                    delete(entity);
                }
                default -> {
                    T beforeEntity = (T) entityConstructor.invoke();
                    T afterEntity = (T) entityConstructor.invoke();
                    for (Map.Entry<String, TypeVarHandle<?>> entityField : entityFieldMap.entrySet()) {
                        String beforeValueStr = canalMessage.getBeforeColumnMap().get(entityField.getKey());
                        if (beforeValueStr != null) {
                            Object beforeValue = conversionService.convert(beforeValueStr, entityField.getValue().getType());
                            entityField.getValue().getVarHandle().set(beforeEntity, beforeValue);
                        }
                        String afterValueStr = canalMessage.getAfterColumnMap().get(entityField.getKey());
                        if (afterValueStr != null) {
                            Object afterValue = conversionService.convert(afterValueStr, entityField.getValue().getType());
                            entityField.getValue().getVarHandle().set(afterEntity, afterValue);
                        }
                    }
                    update(beforeEntity, afterEntity);
                }
            }
        } catch (Throwable t) {
            throw new CanalMessageHandlerException(canalMessageContext.entityClass().getName() + " invoke constructor error", t);
        }
    }

    void insert(T entity);

    void update(T beforeEntity, T afterEntity);

    void delete(T entity);
}
