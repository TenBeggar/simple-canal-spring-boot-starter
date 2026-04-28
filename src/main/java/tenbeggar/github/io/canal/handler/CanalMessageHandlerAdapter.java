package tenbeggar.github.io.canal.handler;

import tenbeggar.github.io.canal.annotation.TableField;
import tenbeggar.github.io.canal.annotation.TableName;
import tenbeggar.github.io.canal.interceptor.CanalMessageHandlerExecutionChain;
import tenbeggar.github.io.canal.utils.CanalMessage;
import org.springframework.core.ResolvableType;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.convert.ConversionService;
import tenbeggar.github.io.canal.utils.TypeVarHandle;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.invoke.VarHandle;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

public class CanalMessageHandlerAdapter<T> {

    private final CanalMessageHandler<T> canalMessageHandler;
    private final CanalMessageHandlerExecutionChain canalMessageHandlerExecutionChain;

    private final ConversionService conversionService;
    private final Class<T> entityClass;
    private final String canalClientName;
    private final String databaseTableName;
    private final MethodHandle entityConstructor;
    private final Map<String, TypeVarHandle<?>> entityFieldMap = new HashMap<>();

    private final CanalMessageContext<T> canalMessageContext;

    public CanalMessageHandlerAdapter(CanalMessageHandler<T> canalMessageHandler, CanalMessageHandlerExecutionChain canalMessageHandlerExecutionChain, ConversionService conversionService) {
        if (canalMessageHandler == null) {
            throw new CanalMessageHandlerException("CanalMessageHandler cannot be null");
        }
        this.canalMessageHandler = canalMessageHandler;
        this.canalMessageHandlerExecutionChain = canalMessageHandlerExecutionChain;

        this.conversionService = conversionService;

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
        this.canalClientName = tableName.canalClientName();
        this.databaseTableName = tableName.value();

        try {
            MethodHandles.Lookup lookup = MethodHandles.lookup();

            this.entityConstructor = lookup.findConstructor(resolve, MethodType.methodType(void.class));

            Field[] declaredFields = resolve.getDeclaredFields();
            for (Field declaredField : declaredFields) {
                String fieldName = null;
                TableField tableField = AnnotatedElementUtils.findMergedAnnotation(declaredField, TableField.class);
                if (tableField != null) {
                    if (!tableField.exist()) {
                        continue;
                    }
                    fieldName = tableField.value();
                }
                if (fieldName == null) {
                    fieldName = camelToSnakeRegex(declaredField.getName());
                }
                MethodHandles.Lookup privateLookup = MethodHandles.privateLookupIn(resolve, lookup);
                VarHandle varHandle = privateLookup.findVarHandle(resolve, declaredField.getName(), declaredField.getType());
                TypeVarHandle<?> typeVarHandle = new TypeVarHandle<>(declaredField.getType(), varHandle);
                this.entityFieldMap.put(fieldName, typeVarHandle);
            }

            this.canalMessageContext = new CanalMessageContext<>(
                    this.canalMessageHandler, this.conversionService,
                    this.canalClientName, this.databaseTableName,
                    this.entityClass, this.entityConstructor, this.entityFieldMap
            );

        } catch (NoSuchMethodException noSuchMethodException) {
            throw new CanalMessageHandlerException("Entity class must have a no-argument constructor", noSuchMethodException);
        } catch (NoSuchFieldException | IllegalAccessException exception) {
            throw new CanalMessageHandlerException("Entity class parsing field failed", exception);
        }
    }

    public void process(CanalMessage canalMessage) {
        if (this.canalMessageHandlerExecutionChain == null) {
            try {
                this.canalMessageHandler.process(canalMessage, this.canalMessageContext);
            } catch (Throwable ignored) {
            }
            return;
        }
        try {
            // 前置处理
            if (!this.canalMessageHandlerExecutionChain.applyPreHandle(canalMessage, this.canalMessageContext)) {
                return;
            }
            // 业务处理
            this.canalMessageHandler.process(canalMessage, this.canalMessageContext);
            // 后置处理
            this.canalMessageHandlerExecutionChain.applyPostHandle(canalMessage, this.canalMessageContext);
        } catch (Throwable error) {
            // 异常处理
            this.canalMessageHandlerExecutionChain.applyOnError(canalMessage, this.canalMessageContext, error);
            throw new RuntimeException(error);
        }
    }

    public static String camelToSnakeRegex(String camelCase) {
        if (camelCase == null || camelCase.trim().isEmpty()) {
            return camelCase;
        }

        // (?<=[a-z])[A-Z] - 正则解释：在小写字母后的大写字母前插入下划线
        return camelCase.trim().replaceAll("(?<=[a-z])[A-Z]", "_$0")
                .toLowerCase();
    }

    public CanalMessageHandler<T> getCanalMessageHandler() {
        return canalMessageHandler;
    }

    public CanalMessageHandlerExecutionChain getCanalMessageHandlerExecutionChain() {
        return canalMessageHandlerExecutionChain;
    }

    public ConversionService getConversionService() {
        return conversionService;
    }

    public Class<T> getEntityClass() {
        return entityClass;
    }

    public String getCanalClientName() {
        return canalClientName;
    }

    public String getDatabaseTableName() {
        return databaseTableName;
    }

    public MethodHandle getEntityConstructor() {
        return entityConstructor;
    }

    public Map<String, TypeVarHandle<?>> getEntityFieldMap() {
        return entityFieldMap;
    }

    public CanalMessageContext<T> getCanalMessageContext() {
        return canalMessageContext;
    }
}
