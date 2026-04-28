package tenbeggar.github.io.canal.interceptor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class CanalMessageHandlerInterceptorRegistry {

    private final List<CanalMessageHandlerInterceptorRegistration> canalMessageHandlerInterceptorRegistrations = new ArrayList<>();

    public CanalMessageHandlerInterceptorRegistration addCanalMessageHandlerInterceptor(CanalMessageHandlerInterceptor canalMessageHandlerInterceptor) {
        CanalMessageHandlerInterceptorRegistration canalMessageHandlerInterceptorRegistration = new CanalMessageHandlerInterceptorRegistration(canalMessageHandlerInterceptor);
        this.canalMessageHandlerInterceptorRegistrations.add(canalMessageHandlerInterceptorRegistration);
        return canalMessageHandlerInterceptorRegistration;
    }

    public void sort() {
        canalMessageHandlerInterceptorRegistrations.sort(Comparator.comparingInt(CanalMessageHandlerInterceptorRegistration::getOrder));
    }

    public List<CanalMessageHandlerInterceptorRegistration> getCanalMessageHandlerInterceptorRegistrations() {
        return canalMessageHandlerInterceptorRegistrations;
    }
}
