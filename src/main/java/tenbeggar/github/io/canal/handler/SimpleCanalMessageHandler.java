package tenbeggar.github.io.canal.handler;

import org.springframework.core.convert.ConversionService;
import tenbeggar.github.io.canal.utils.CanalMessage;
import tenbeggar.github.io.canal.utils.TypeVarHandle;

import java.lang.invoke.MethodHandle;
import java.util.Map;

/**
 * 简化的 Canal 消息处理器接口
 * <p>
 * 将不同类型的变更（INSERT/UPDATE/DELETE）分方法处理，使用更便捷
 * </p>
 *
 * @param <T> 对应的实体类型
 * @author TenBeggar
 * @since 2.0.0
 */
public interface SimpleCanalMessageHandler<T> extends CanalMessageHandler<T> {

    /**
     * 统一处理入口，根据消息类型分发到具体方法
     *
     * @param canalMessage        Canal 消息
     * @param canalMessageContext 消息上下文
     */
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
                            Object afterValue = conversionService.convert(afterValueStr, entityField.getValue().type());
                            entityField.getValue().varHandle().set(entity, afterValue);
                        }
                    }
                    insert(entity);
                }
                case DELETE -> {
                    T entity = (T) entityConstructor.invoke();
                    for (Map.Entry<String, TypeVarHandle<?>> entityField : entityFieldMap.entrySet()) {
                        String beforeValueStr = canalMessage.getBeforeColumnMap().get(entityField.getKey());
                        if (beforeValueStr != null) {
                            Object beforeValue = conversionService.convert(beforeValueStr, entityField.getValue().type());
                            entityField.getValue().varHandle().set(entity, beforeValue);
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
                            Object beforeValue = conversionService.convert(beforeValueStr, entityField.getValue().type());
                            entityField.getValue().varHandle().set(beforeEntity, beforeValue);
                        }
                        String afterValueStr = canalMessage.getAfterColumnMap().get(entityField.getKey());
                        if (afterValueStr != null) {
                            Object afterValue = conversionService.convert(afterValueStr, entityField.getValue().type());
                            entityField.getValue().varHandle().set(afterEntity, afterValue);
                        }
                    }
                    update(beforeEntity, afterEntity);
                }
            }
        } catch (Throwable t) {
            throw new CanalMessageHandlerException(canalMessageContext.entityClass().getName() + " process error: " + canalMessage, t);
        }
    }

    /**
     * 处理 INSERT 类型的数据变更
     *
     * @param entity 变更后的实体对象
     */
    void insert(T entity);

    /**
     * 处理 UPDATE 类型的数据变更
     *
     * @param beforeEntity 变更前的实体对象
     * @param afterEntity  变更后的实体对象
     */
    void update(T beforeEntity, T afterEntity);

    /**
     * 处理 DELETE 类型的数据变更
     *
     * @param entity 变更前的实体对象
     */
    void delete(T entity);
}
