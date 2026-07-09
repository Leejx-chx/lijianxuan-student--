package com.scm.auth.service;

import com.scm.auth.entity.SysUser;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthSessionService {

    private final Map<String, SessionUser> sessions = new ConcurrentHashMap<>();

    public void register(String token, SysUser user) {
        if (token == null || user == null) {
            return;
        }
        sessions.put(token, new SessionUser(user.getId(), user.getUsername(), user.getUserType(), user.getSupplierId()));
    }

    public SessionUser findByToken(String token) {
        if (token == null) {
            return null;
        }
        return sessions.get(token);
    }

    public void revokeToken(String token) {
        if (token != null) {
            sessions.remove(token);
        }
    }

    public void revokeBySupplierId(Long supplierId) {
        if (supplierId == null) {
            return;
        }
        sessions.entrySet().removeIf(entry -> supplierId.equals(entry.getValue().supplierId()));
    }

    public record SessionUser(Long userId, String username, String role, Long supplierId) {
    }
}
