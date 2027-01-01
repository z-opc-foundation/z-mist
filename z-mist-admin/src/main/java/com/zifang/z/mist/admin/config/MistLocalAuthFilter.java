package com.zifang.z.mist.admin.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 独立部署形态的本地 token 认证过滤器：把有效登录 token 还原为 SecurityContext 主体。
 * 无 token/无效 token 不设置主体，由方法级 @PreAuthorize 拒绝访问。
 */
public class MistLocalAuthFilter extends OncePerRequestFilter {

    private static final List<GrantedAuthority> AUTHORITIES = List.of(
            new SimpleGrantedAuthority("mist:secret:read"),
            new SimpleGrantedAuthority("mist:secret:write"));

    private final MistLoginTokenStore tokenStore;

    public MistLocalAuthFilter(MistLoginTokenStore tokenStore) {
        this.tokenStore = tokenStore;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        try {
            String token = bearerToken(request);
            String username = tokenStore.resolve(token);
            if (username != null && !username.isEmpty()) {
                SecurityContext ctx = SecurityContextHolder.createEmptyContext();
                ctx.setAuthentication(new UsernamePasswordAuthenticationToken(
                        username, null, new ArrayList<GrantedAuthority>(AUTHORITIES)));
                SecurityContextHolder.setContext(ctx);
            }
            filterChain.doFilter(request, response);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private String bearerToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null || header.isEmpty()) {
            return null;
        }
        if (header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        return header;
    }
}
