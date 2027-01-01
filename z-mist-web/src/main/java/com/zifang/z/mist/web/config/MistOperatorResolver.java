package com.zifang.z.mist.web.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.lang.reflect.Method;

/**
 * 审计操作者解析：只信任已认证主体，不再读取可伪造的 X-Staff-No 请求头。
 * <p>
 * 宿主（z-opc）由 SsoInterceptor 验签后写入 {@code ssoUser} 请求属性，再由
 * SsoSecurityBridge 映射成 Spring Security Authentication；本解析器优先取
 * SecurityContext 主体，其次才兜底读取请求属性中的 userId/username（同样来自验签结果）。
 */
public final class MistOperatorResolver {

    private MistOperatorResolver() {
    }

    public static String resolve(HttpServletRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            String name = auth.getName();
            if (isRealName(name)) {
                return name;
            }
        }
        Object ssoUser = request == null ? null : request.getAttribute("ssoUser");
        if (ssoUser != null) {
            String username = invokeGetter(ssoUser, "getUsername");
            if (isRealName(username)) {
                return username;
            }
            String userId = invokeGetter(ssoUser, "getUserId");
            if (isRealName(userId)) {
                return userId;
            }
        }
        return "anonymous";
    }

    private static boolean isRealName(String name) {
        return name != null && !name.trim().isEmpty() && !"anonymousUser".equals(name);
    }

    private static String invokeGetter(Object target, String methodName) {
        try {
            Method method = target.getClass().getMethod(methodName);
            Object value = method.invoke(target);
            return value == null ? null : String.valueOf(value);
        } catch (Exception ignored) {
            return null;
        }
    }
}
