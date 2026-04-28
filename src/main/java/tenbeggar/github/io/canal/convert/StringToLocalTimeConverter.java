package tenbeggar.github.io.canal.convert;

import org.springframework.core.convert.converter.Converter;
import org.springframework.lang.NonNull;
import org.springframework.util.StringUtils;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;

public class StringToLocalTimeConverter implements Converter<String, LocalTime> {

    private static final List<String> FORMATS = Arrays.asList(
            "HH:mm:ss",
            "HH:mm:ss.SSS"
    );

    @Override
    public LocalTime convert(@NonNull String source) {
        if (!StringUtils.hasText(source)) {
            return null;
        }
        String trimmed = source.trim();
        for (String format : FORMATS) {
            try {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern(format);
                return LocalTime.parse(trimmed, formatter);
            } catch (DateTimeParseException ignored) {
                // Try next format
            }
        }
        throw new DateTimeParseException("Unable to parse time: " + trimmed, trimmed, 0);
    }
}