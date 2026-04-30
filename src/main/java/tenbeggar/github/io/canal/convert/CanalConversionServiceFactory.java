package tenbeggar.github.io.canal.convert;

import org.springframework.boot.convert.ApplicationConversionService;
import org.springframework.core.convert.support.GenericConversionService;

/**
 * Canal 类型转换服务工厂
 * <p>
 * 创建并配置 ConversionService，添加内置的 String 到日期时间类型的转换器
 * </p>
 *
 * @author TenBeggar
 * @since 2.0.0
 */
public final class CanalConversionServiceFactory {

    /**
     * 私有构造函数，防止实例化
     */
    private CanalConversionServiceFactory() {
    }

    /**
     * 创建配置好的 ConversionService
     * <p>
     * 创建一个 ApplicationConversionService 并添加内置的日期时间转换器
     * </p>
     *
     * @return 配置好的 ConversionService
     */
    public static GenericConversionService create() {
        GenericConversionService genericConversionService = new ApplicationConversionService();
        addConverters(genericConversionService);
        return genericConversionService;
    }

    /**
     * 向 ConversionService 添加转换器
     * <p>
     * 添加：
     * <ul>
     *     <li>String -> LocalDateTime</li>
     *     <li>String -> LocalDate</li>
     *     <li>String -> LocalTime</li>
     * </ul>
     * </p>
     *
     * @param genericConversionService 要配置的 ConversionService
     */
    public static void addConverters(GenericConversionService genericConversionService) {
        genericConversionService.addConverter(new StringToLocalDateTimeConverter());
        genericConversionService.addConverter(new StringToLocalDateConverter());
        genericConversionService.addConverter(new StringToLocalTimeConverter());
    }
}