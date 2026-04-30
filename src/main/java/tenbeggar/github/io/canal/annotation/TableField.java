package tenbeggar.github.io.canal.annotation;

import java.lang.annotation.*;

/**
 * 标识数据库字段与实体类字段的映射关系
 * <p>
 * 用于自定义字段映射规则或忽略不需要映射的字段
 * </p>
 *
 * @author TenBeggar
 * @since 1.0.0
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.ANNOTATION_TYPE})
public @interface TableField {

    /**
     * 数据库字段名
     * <p>
     * 不指定时默认使用驼峰转下划线规则转换
     * </p>
     *
     * @return 数据库字段名
     */
    String value() default "";

    /**
     * 该字段是否存在于数据库表中
     * <p>
     * 设置为 false 时，该字段不会参与 Canal 消息的映射
     * </p>
     *
     * @return 是否存在
     */
    boolean exist() default true;
}
