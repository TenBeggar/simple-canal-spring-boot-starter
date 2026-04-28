package tenbeggar.github.io.canal.handler;

import org.springframework.core.convert.ConversionService;
import tenbeggar.github.io.canal.utils.TypeVarHandle;

import java.lang.invoke.MethodHandle;
import java.util.Map;

public record CanalMessageContext<T>(CanalMessageHandler<T> canalMessageHandler, ConversionService conversionService,
                                     String canalClientName, String databaseTableName,
                                     Class<T> entityClass, MethodHandle entityConstructor,
                                     Map<String, TypeVarHandle<?>> entityFieldMap) {
}
