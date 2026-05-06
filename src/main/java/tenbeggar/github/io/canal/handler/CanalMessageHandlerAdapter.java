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

/**
 * Canal 消息处理器适配器
 * <p>
 * 负责将原始 Canal 消息转换为实体对象并调用对应的消息处理器，
 * 同时管理拦截器链的执行流程（前置处理 → 业务处理 → 后置处理 → 异常处理）。
 * 通过注解 {@link tenbeggar.github.io.canal.annotation.TableName @TableName} 和
 * {@link tenbeggar.github.io.canal.annotation.TableField @TableField} 解析实体映射关系，
 * 使用 {@link java.lang.invoke.VarHandle} 优化反射性能。
 * </p>
 *
 * @param <T> 对应的实体类型
 * @author TenBeggar
 * @since 2.0.0
 */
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

    /**
     * 处理 Canal 消息，执行拦截器链和业务处理器
     *
     * @param canalMessage Canal 消息
     */
    public void process(CanalMessage canalMessage) {
        if (canalMessageHandlerExecutionChain == null) {
            try {
                canalMessageHandler.process(canalMessage, canalMessageContext);
            } catch (Throwable error) {
                throw new RuntimeException(error);
            }
            return;
        }
        try {
            // 前置处理
            if (!canalMessageHandlerExecutionChain.applyPreHandle(canalMessage, canalMessageContext)) {
                return;
            }
            // 业务处理
            canalMessageHandler.process(canalMessage, canalMessageContext);
            // 后置处理
            canalMessageHandlerExecutionChain.applyPostHandle(canalMessage, canalMessageContext);
        } catch (Exception e) {
            // 异常处理
            canalMessageHandlerExecutionChain.applyOnError(canalMessage, canalMessageContext, e);
            throw new RuntimeException(e);
        }
    }

    /**
     * 驼峰命名转下划线命名
     * <p>
     * 使用正则表达式在小写字母后的大写字母前插入下划线，并转为小写。
     * 例如：{@code createTime} → {@code create_time}
     * </p>
     *
     * @param camelCase 驼峰命名字符串
     * @return 下划线命名字符串
     */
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
