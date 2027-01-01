package com.zifang.z.mist.web.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;

/**
 * FEATURE022: 启用 @PreAuthorize 注解生效。
 * <p>
 * 必须配合 z-ctc-sso 或宿主 SSO 桥接提供的 SecurityContext 才能真正校验权限。
 * 方法级注解要求已认证主体且具备对应 mist:secret:* 权限，未认证请求一律拒绝。
 */
@Configuration
@EnableGlobalMethodSecurity(prePostEnabled = true)
public class MistSecurityConfig {
}
