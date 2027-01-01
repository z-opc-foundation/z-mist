package com.zifang.z.mist.admin.config;

import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * z-mist-admin 独立部署时的本地登录 token 存储（内存、带过期时间）。
 * <p>
 * 登录成功签发不可预测的随机 token，过滤器按 token 还原认证主体；
 * 登出立即撤销。仅用于独立部署形态，平台嵌入形态走 z-ctc SSO。
 */
@Component
public class MistLoginTokenStore {

    private static final long TTL_MILLIS = 8L * 60L * 60L * 1000L;

    private final ConcurrentHashMap<String, Entry> tokens = new ConcurrentHashMap<>();

    public String issue(String username) {
        purgeExpired();
        String token = UUID.randomUUID().toString().replace("-", "");
        tokens.put(token, new Entry(username, System.currentTimeMillis() + TTL_MILLIS));
        return token;
    }

    public String resolve(String token) {
        if (token == null || token.isEmpty()) {
            return null;
        }
        Entry entry = tokens.get(token);
        if (entry == null) {
            return null;
        }
        if (entry.expireAt <= System.currentTimeMillis()) {
            tokens.remove(token);
            return null;
        }
        return entry.username;
    }

    public void revoke(String token) {
        if (token != null && !token.isEmpty()) {
            tokens.remove(token);
        }
    }

    private void purgeExpired() {
        long now = System.currentTimeMillis();
        tokens.entrySet().removeIf(e -> e.getValue().expireAt <= now);
    }

    private static final class Entry {
        private final String username;
        private final long expireAt;

        private Entry(String username, long expireAt) {
            this.username = username;
            this.expireAt = expireAt;
        }
    }
}
