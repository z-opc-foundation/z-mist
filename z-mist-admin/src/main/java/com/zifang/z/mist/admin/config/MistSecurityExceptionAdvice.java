package com.zifang.z.mist.admin.config;

import com.zifang.z.mist.common.Result;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 把方法级 @PreAuthorize 的认证/授权异常映射为标准 401/403 信封，避免被兜底成 500。
 */
@RestControllerAdvice(basePackages = "com.zifang.z.mist.admin.api")
public class MistSecurityExceptionAdvice {

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Result<?>> handleAuthentication(AuthenticationException e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Result.fail("未登录或登录已失效"));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Result<?>> handleAccessDenied(AccessDeniedException e) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Result.fail("无权限访问"));
    }
}
