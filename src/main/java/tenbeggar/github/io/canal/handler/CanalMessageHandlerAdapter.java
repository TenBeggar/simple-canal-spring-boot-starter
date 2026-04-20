package tenbeggar.github.io.canal.handler;

import tenbeggar.github.io.canal.annotation.TableField;
import tenbeggar.github.io.canal.annotation.TableName;
import tenbeggar.github.io.canal.utils.CanalMessage;
import tenbeggar.github.io.canal.utils.CanalMessageType;
import tenbeggar.github.io.canal.utils.NameConverterUtils;
import org.springframework.boot.autoconfigure.web.format.DateTimeFormatters;
import org.springframework.boot.autoconfigure.web.format.WebConversionService;
import org.springframework.core.ResolvableType;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.core.convert.ConversionService;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.invoke.VarHandle;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

public class CanalMessageHandlerAdapter<T> {

    private final CanalMessageHandler<T> canalMessageHandler;
    private final ConversionService conversionService;

    private final Class<T> entityClass;
    private final String databaseTableName;
    private final MethodHandle entityConstructor;
    private final Map<String, TypeVarHandle> entityFieldMap = new HashMap<>();


    public CanalMessageHandlerAdapter(CanalMessageHandler<T> canalMessageHandler) {
        if (canalMessageHandler == null) {
            throw new CanalMessageHandlerException("CanalMessageHandler cannot be null");
        }
        this.canalMessageHandler = canalMessageHandler;
        this.conversionService = new WebConversionService(new DateTimeFormatters());

        ResolvableType customCanalMessageHandler = ResolvableType.forInstance(canalMessageHandler).as(CanalMessageHandler.class);
        ResolvableType generic = customCanalMessageHandler.getGeneric(0);
        Class<?> resolve = generic.resolve();
        if (resolve == null) {
            throw new CanalMessageHandlerException(String.format("Cannot convert from %s to CanalMessageHandler<?>", canalMessageHandler.getClass().getSimpleName()));
        }

        this.entityClass = (Class<T>) resolve;

        TableName tableName = AnnotatedElementUtils.findMergedAnnotation(resolve, TableName.class);
        if (tableName == null) {
            throw new CanalMessageHandlerException(String.format("Please set the @TableName for %s", resolve.getSimpleName()));
        }
        this.databaseTableName = (String) AnnotationUtils.getValue(tableName, "value");

        try {
            MethodHandles.Lookup lookup = MethodHandles.lookup();

            this.entityConstructor = lookup.findConstructor(resolve, MethodType.methodType(void.class));

            Field[] declaredFields = resolve.getDeclaredFields();
            for (Field declaredField : declaredFields) {
                String fieldName;
                TableField tableField = AnnotatedElementUtils.findMergedAnnotation(declaredField, TableField.class);
                if (tableField == null) {
                    fieldName = NameConverterUtils.camelToSnakeRegex(declaredField.getName());
                } else {
                    fieldName = (String) AnnotationUtils.getValue(tableField, "value");
                }

                MethodHandles.Lookup privateLookup = MethodHandles.privateLookupIn(resolve, lookup);
                VarHandle varHandle = privateLookup.findVarHandle(resolve, declaredField.getName(), declaredField.getType());
                TypeVarHandle typeVarHandle = new TypeVarHandle(declaredField.getType(), varHandle);
                this.entityFieldMap.put(fieldName, typeVarHandle);
            }
        } catch (NoSuchMethodException noSuchMethodException) {
            throw new CanalMessageHandlerException("Entity class must have a no-argument constructor");
        } catch (NoSuchFieldException | IllegalAccessException exception) {
            throw new CanalMessageHandlerException("Entity class parsing field failed", exception);
        }
    }

    public void process(CanalMessage canalMessage) throws Throwable {
        CanalMessageType canalMessageType = canalMessage.getCanalMessageType();
        T beforeEntity = null;
        T afterEntity = null;

        switch (canalMessageType) {
            case INSERT -> {
                afterEntity = (T) this.entityConstructor.invoke();
                for (Map.Entry<String, TypeVarHandle> entityField : this.entityFieldMap.entrySet()) {
                    String afterValueStr = canalMessage.getAfterColumnMap().get(entityField.getKey());
                    if (afterValueStr != null) {
                        Object afterValue = this.conversionService.convert(afterValueStr, entityField.getValue().getType());
                        entityField.getValue().getVarHandle().set(afterEntity, afterValue);
                    }
                }
            }
            case DELETE -> {
                beforeEntity = (T) this.entityConstructor.invoke();
                for (Map.Entry<String, TypeVarHandle> entityField : this.entityFieldMap.entrySet()) {
                    String beforeValueStr = canalMessage.getBeforeColumnMap().get(entityField.getKey());
                    if (beforeValueStr != null) {
                        Object beforeValue = this.conversionService.convert(beforeValueStr, entityField.getValue().getType());
                        entityField.getValue().getVarHandle().set(beforeEntity, beforeValue);
                    }
                }
            }
            default -> {
                beforeEntity = (T) this.entityConstructor.invoke();
                afterEntity = (T) this.entityConstructor.invoke();
                for (Map.Entry<String, TypeVarHandle> entityField : this.entityFieldMap.entrySet()) {
                    String beforeValueStr = canalMessage.getBeforeColumnMap().get(entityField.getKey());
                    if (beforeValueStr != null) {
                        Object beforeValue = this.conversionService.convert(beforeValueStr, entityField.getValue().getType());
                        entityField.getValue().getVarHandle().set(beforeEntity, beforeValue);
                    }
                    String afterValueStr = canalMessage.getAfterColumnMap().get(entityField.getKey());
                    if (afterValueStr != null) {
                        Object afterValue = this.conversionService.convert(afterValueStr, entityField.getValue().getType());
                        entityField.getValue().getVarHandle().set(afterEntity, afterValue);
                    }
                }
            }
        }

        this.canalMessageHandler.process(canalMessageType, beforeEntity, afterEntity);
    }

    private class TypeVarHandle {
        private Class type;
        private VarHandle varHandle;

        public TypeVarHandle(Class type, VarHandle varHandle) {
            this.type = type;
            this.varHandle = varHandle;
        }

        public Class getType() {
            return type;
        }

        public void setType(Class type) {
            this.type = type;
        }

        public VarHandle getVarHandle() {
            return varHandle;
        }

        public void setVarHandle(VarHandle varHandle) {
            this.varHandle = varHandle;
        }
    }

    public CanalMessageHandler<T> getCanalMessageHandler() {
        return canalMessageHandler;
    }

    public ConversionService getConversionService() {
        return conversionService;
    }

    public Class<T> getEntityClass() {
        return entityClass;
    }

    public String getDatabaseTableName() {
        return databaseTableName;
    }

    public MethodHandle getEntityConstructor() {
        return entityConstructor;
    }

    public Map<String, TypeVarHandle> getEntityFieldMap() {
        return entityFieldMap;
    }
}
