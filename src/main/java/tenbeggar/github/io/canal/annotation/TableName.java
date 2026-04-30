package tenbeggar.github.io.canal.annotation;

import org.springframework.core.annotation.AliasFor;

import java.lang.annotation.*;

/**
 * 标识数据库表与实体类的映射关系
 * <p>
 * 使用此注解标注的实体类可以被 Canal 消息处理器识别并处理对应表的数据变更
 * </p>
 *
 * @author TenBeggar
 * @since 1.0.0
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.ANNOTATION_TYPE})
public @interface TableName {

    /**
     * 数据库表名（格式：database.table）
     * <p>
     * 与 databaseTableName 互为别名
     * </p>
     *
     * @return 数据库表名
     */
    @AliasFor("databaseTableName")
    String value() default "";

    /**
     * 数据库表名（格式：database.table）
     * <p>
     * 与 value 互为别名
     * </p>
     *
     * @return 数据库表名
     */
    @AliasFor("value")
    String databaseTableName() default "";

    /**
     * 指定 Canal 客户端名称
     * <p>
     * 用于多客户端场景，指定该处理器由哪个 Canal 客户端处理
     * 为空时表示所有客户端都可以处理
     * </p>
     *
     * @return Canal 客户端名称
     */
    String canalClientName() default "";
}
