package tenbeggar.github.io.canal.annotation;

import org.springframework.core.annotation.AliasFor;

import java.lang.annotation.*;

@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.ANNOTATION_TYPE})
public @interface TableName {

    @AliasFor("databaseTableName")
    String value() default "";

    @AliasFor("value")
    String databaseTableName() default "";

    String canalClientName() default "";
}
