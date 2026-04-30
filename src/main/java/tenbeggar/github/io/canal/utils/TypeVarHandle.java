package tenbeggar.github.io.canal.utils;

import java.lang.invoke.VarHandle;

/**
 * 类型化的 VarHandle 包装类
 * <p>
 * 保存字段类型和对应的 VarHandle，用于在运行时高效地访问和修改对象字段
 * </p>
 *
 * @param <T>       字段类型
 * @param type      字段类型
 * @param varHandle 字段的 VarHandle，用于高效访问
 * @author TenBeggar
 * @since 2.0.0
 */
public record TypeVarHandle<T>(Class<T> type, VarHandle varHandle) {
}
