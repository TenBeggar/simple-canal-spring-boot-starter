package tenbeggar.github.io.canal.utils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class NameConverterUtils {

    public static String kebabToCamel(String name) {
        if (name == null || name.trim().isEmpty()) {
            return name;
        }

        Pattern pattern = Pattern.compile("-([a-z])");
        Matcher matcher = pattern.matcher(name.trim().toLowerCase());
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            matcher.appendReplacement(result, matcher.group(1).toUpperCase());
        }
        matcher.appendTail(result);

        return result.toString();
    }

    public static String camelToSnakeRegex(String camelCase) {
        if (camelCase == null || camelCase.trim().isEmpty()) {
            return camelCase;
        }

        // (?<=[a-z])[A-Z] - 正则解释：在小写字母后的大写字母前插入下划线
        return camelCase.trim().replaceAll("(?<=[a-z])[A-Z]", "_$0")
                .toLowerCase();
    }
}
