package com.kapp.trade.domain.enums;

public enum PaymentChannel {
    ALIPAY,
    WECHAT_PAY,
    APPLE_IAP,
    GOOGLE_PLAY;

    public static PaymentChannel fromPathSegment(String segment) {
        if (segment == null) {
            throw new IllegalArgumentException("Channel segment cannot be null");
        }
        return switch (segment.trim().toLowerCase()) {
            case "alipay" -> ALIPAY;
            case "wechat", "wechat_pay" -> WECHAT_PAY;
            case "apple", "apple_iap" -> APPLE_IAP;
            case "google", "google_play" -> GOOGLE_PLAY;
            default -> throw new IllegalArgumentException("Unsupported payment channel: " + segment);
        };
    }
}
