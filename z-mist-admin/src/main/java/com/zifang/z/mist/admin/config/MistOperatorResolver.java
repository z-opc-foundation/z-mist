package com.zifang.z.mist.admin.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.lang.reflect.Method;

/**
 * 审计操作者解析：只信任已认证主体，不再读取可伪造的 X-Staff-No 请求头。
 * <p>
 * 独立部署时由本地登录过滤器写入 SecurityContext；嵌入宿主时由 SSO 桥接写入。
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
