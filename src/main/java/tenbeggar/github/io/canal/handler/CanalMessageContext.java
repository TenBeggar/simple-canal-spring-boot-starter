package tenbeggar.github.io.canal.handler;

import org.springframework.core.convert.ConversionService;
import tenbeggar.github.io.canal.utils.TypeVarHandle;

import java.lang.invoke.MethodHandle;
import java.util.Map;

/**
 * Canal 消息处理上下文
 * <p>
 * 包含消息处理过程中需要的所有信息：处理器、转换服务、客户端名称、
 * 表名、实体类信息、构造方法、字段映射等
 * </p>
 *
 * @param canalMessageHandler 消息处理器
 * @param conversionService   类型转换服务
 * @param canalClientName     Canal 客户端名称
 * @param databaseTableName   数据库表名
 * @param entityClass         实体类类型
 * @param entityConstructor   实体类构造方法句柄
 * @param entityFieldMap      实体字段映射（数据库字段名 -> 类型+字段句柄）
 * @param <T>                 实体类型
 * @author TenBeggar
 * @since 2.0.0
 */
public record CanalMessageContext<T>(CanalMessageHandler<T> canalMessageHandler, ConversionService conversionService,
                                     String canalClientName, String databaseTableName,
                                     Class<T> entityClass, MethodHandle entityConstructor,
                                     Map<String, TypeVarHandle<?>> entityFieldMap) {
}
