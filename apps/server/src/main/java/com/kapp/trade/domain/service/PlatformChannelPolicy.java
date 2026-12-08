package com.kapp.trade.domain.service;

import com.kapp.trade.domain.enums.PaymentChannel;
import com.kapp.trade.domain.model.TradeException;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/**
 * Enforces payment channel rules per client platform (e.g., iOS App Store IAP compliance).
 */
public final class PlatformChannelPolicy {

    private PlatformChannelPolicy() {}

    public static String normalizePlatform(String clientPlatform) {
        if (clientPlatform == null || clientPlatform.isBlank()) {
            return "ALL";
        }
        return clientPlatform.trim().toUpperCase(Locale.ROOT);
    }

    public static Set<PaymentChannel> allowedChannels(String clientPlatform) {
        return switch (normalizePlatform(clientPlatform)) {
            case "IOS" -> EnumSet.of(PaymentChannel.APPLE_IAP);
            case "ANDROID" -> EnumSet.of(PaymentChannel.ALIPAY, PaymentChannel.WECHAT_PAY, PaymentChannel.GOOGLE_PLAY);
            case "WEB" -> EnumSet.of(PaymentChannel.ALIPAY, PaymentChannel.WECHAT_PAY);
            default -> EnumSet.allOf(PaymentChannel.class);
        };
    }

    public static void requirePlatformSupportsChannel(String clientPlatform, PaymentChannel channel) {
        if (!allowedChannels(clientPlatform).contains(channel)) {
            throw TradeException.badRequest("PLATFORM_CHANNEL_NOT_ALLOWED",
                    "当前客户端平台(" + normalizePlatform(clientPlatform) + ")不允许使用渠道: " + channel.name());
        }
    }
}
