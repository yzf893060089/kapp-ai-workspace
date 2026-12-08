package com.kapp.trade.domain.model;

/**
 * Unified pure domain/business exception shared across all layers.
 */
public class TradeException extends RuntimeException {

    private final String code;

    public TradeException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public static TradeException notFound(String message) {
        return new TradeException("NOT_FOUND", message);
    }

    public static TradeException forbidden(String message) {
        return new TradeException("FORBIDDEN", message);
    }

    public static TradeException unauthorized(String message) {
        return new TradeException("UNAUTHORIZED", message);
    }

    public static TradeException badRequest(String code, String message) {
        return new TradeException(code, message);
    }
}
