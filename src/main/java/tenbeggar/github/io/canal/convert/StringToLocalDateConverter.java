package tenbeggar.github.io.canal.convert;

import org.springframework.core.convert.converter.Converter;
import org.springframework.lang.NonNull;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

public class StringToLocalDateConverter implements Converter<String, LocalDate> {

    private static final List<String> FORMATS = List.of(
            "yyyy-MM-dd"
    );

    @Override
    public LocalDate convert(@NonNull String source) {
        if (!StringUtils.hasText(source)) {
            return null;
        }
        String trimmed = source.trim();
        for (String format : FORMATS) {
            try {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern(format);
                return LocalDate.parse(trimmed, formatter);
            } catch (DateTimeParseException ignored) {
                // Try next format
            }
        }
        throw new DateTimeParseException("Unable to parse date: " + trimmed, trimmed, 0);
    }
}