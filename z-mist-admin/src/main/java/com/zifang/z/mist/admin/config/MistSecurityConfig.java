package com.zifang.z.mist.admin.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * FEATURE022: 启用 @PreAuthorize 注解生效。
 * <p>
 * 独立部署由 {@link MistLocalAuthFilter} 用登录 token 还原 SecurityContext，
 * 未认证请求会被方法级 {@code @PreAuthorize} 拒绝；嵌入宿主时由 z-ctc-sso 写入主体。
 * 显式声明 SecurityFilterChain 关闭 HTTP Basic / formLogin，避免默认行为劫持 API 401。
 */
@Configuration
@EnableGlobalMethodSecurity(prePostEnabled = true)
public class MistSecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, MistLoginTokenStore tokenStore) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .httpBasic(b -> b.disable())
                .formLogin(f -> f.disable())
                .addFilterBefore(new MistLocalAuthFilter(tokenStore), UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}