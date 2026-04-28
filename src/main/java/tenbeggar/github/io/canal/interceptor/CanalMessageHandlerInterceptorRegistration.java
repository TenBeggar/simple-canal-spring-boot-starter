package tenbeggar.github.io.canal.interceptor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.AntPathMatcher;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class CanalMessageHandlerInterceptorRegistration {

    private final Logger log = LoggerFactory.getLogger(CanalMessageHandlerInterceptorRegistration.class);

    private final CanalMessageHandlerInterceptor canalMessageHandlerInterceptor;

    private final List<String> includeCanalClientNames = new ArrayList<>();
    private final List<String> excludeCanalClientNames = new ArrayList<>();

    private final List<String> includeDatabaseTableNames = new ArrayList<>();
    private final List<String> excludeDatabaseTableNames = new ArrayList<>();

    private int order = 0;

    private final AntPathMatcher antPathMatcher = new AntPathMatcher(".");

    public CanalMessageHandlerInterceptorRegistration(CanalMessageHandlerInterceptor canalMessageHandlerInterceptor) {
        this.canalMessageHandlerInterceptor = canalMessageHandlerInterceptor;
    }

    public CanalMessageHandlerInterceptorRegistration addCanalClientNames(String... canalClientNames) {
        this.includeCanalClientNames.addAll(Arrays.asList(canalClientNames));
        return this;
    }

    public CanalMessageHandlerInterceptorRegistration excludeCanalClientNames(String... canalClientNames) {
        this.excludeCanalClientNames.addAll(Arrays.asList(canalClientNames));
        return this;
    }

    public CanalMessageHandlerInterceptorRegistration addDatabaseTableNames(String... databaseTableNames) {
        this.includeDatabaseTableNames.addAll(Arrays.asList(databaseTableNames));
        return this;
    }

    public CanalMessageHandlerInterceptorRegistration excludeDatabaseTableNames(String... databaseTableNames) {
        this.excludeDatabaseTableNames.addAll(Arrays.asList(databaseTableNames));
        return this;
    }

    public CanalMessageHandlerInterceptorRegistration order(int order) {
        this.order = order;
        return this;
    }

    public boolean matches(String canalClientName, String databaseTableName) {
        String canalMessageHandlerInterceptorName = canalMessageHandlerInterceptor.getClass().getName();

        // 检查排除项
        if (matchAny(excludeCanalClientNames, canalClientName)) {
            log.debug("{} exclude CanalClient:{}", canalMessageHandlerInterceptorName, canalClientName);
            return false;
        }
        if (matchAny(excludeDatabaseTableNames, databaseTableName)) {
            log.debug("{} exclude DatabaseTableName:{}", canalMessageHandlerInterceptorName, databaseTableName);
            return false;
        }

        // 检查包含项
        boolean canalClientMatch = includeCanalClientNames.isEmpty() || matchAny(includeCanalClientNames, canalClientName);
        boolean databaseTableMatch = includeDatabaseTableNames.isEmpty() || matchAny(includeDatabaseTableNames, databaseTableName);
        boolean result = canalClientMatch && databaseTableMatch;

        log.debug("{} matches result={}, CanalClient:{}, DatabaseTableName:{}", canalMessageHandlerInterceptorName, result, canalClientName, databaseTableName);
        return result;
    }

    private boolean matchAny(List<String> patterns, String value) {
        if (value == null) {
            return false;
        }
        for (String pattern : patterns) {
            if (antPathMatcher.match(pattern, value)) {
                return true;
            }
        }
        return false;
    }

    public CanalMessageHandlerInterceptor getCanalMessageHandlerInterceptor() {
        return this.canalMessageHandlerInterceptor;
    }

    public int getOrder() {
        return this.order;
    }
}
