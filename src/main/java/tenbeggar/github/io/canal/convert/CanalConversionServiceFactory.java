package tenbeggar.github.io.canal.convert;

import org.springframework.boot.convert.ApplicationConversionService;
import org.springframework.core.convert.support.GenericConversionService;

public final class CanalConversionServiceFactory {

    private CanalConversionServiceFactory() {
    }

    public static GenericConversionService create() {
        GenericConversionService genericConversionService = new ApplicationConversionService();
        addConverters(genericConversionService);
        return genericConversionService;
    }

    public static void addConverters(GenericConversionService genericConversionService) {
        genericConversionService.addConverter(new StringToLocalDateTimeConverter());
        genericConversionService.addConverter(new StringToLocalDateConverter());
        genericConversionService.addConverter(new StringToLocalTimeConverter());
    }
}