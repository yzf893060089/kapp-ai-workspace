package com.kapp.trade.interfaces.client;

import com.kapp.trade.domain.model.TradeException;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Resolves C-end user identity and platform from HTTP headers.
 */
public record ClientContext(String userId, String userNickname, String clientPlatform) {

    public static ClientContext requireUser(HttpServletRequest req) {
        String userId = req.getHeader("X-User-Id");
        if (userId == null || userId.isBlank()) {
            throw TradeException.unauthorized("缺少用户身份请求头 X-User-Id");
        }
        return new ClientContext(userId.trim(), req.getHeader("X-User-Nickname"), resolvePlatform(req));
    }

    public static ClientContext optionalUser(HttpServletRequest req) {
        String userId = req.getHeader("X-User-Id");
        return new ClientContext(
                (userId != null && !userId.isBlank()) ? userId.trim() : null,
                req.getHeader("X-User-Nickname"),
                resolvePlatform(req)
        );
    }

    private static String resolvePlatform(HttpServletRequest req) {
        String header = req.getHeader("X-Client-Platform");
        if (header != null && !header.isBlank()) {
            return header.trim();
        }
        String param = req.getParameter("platform");
        return (param != null && !param.isBlank()) ? param.trim() : "ALL";
    }
}
