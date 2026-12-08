package com.kapp.trade.domain.model;

import java.util.Locale;
import java.util.Objects;

/**
 * Immutable monetary Value Object using integer minor units (cents).
 */
public final class Money {

    private final long cents;
    private final String currency;

    private Money(long cents, String currency) {
        if (currency == null || currency.isBlank()) {
            throw TradeException.badRequest("INVALID_CURRENCY", "币种不能为空");
        }
        this.cents = cents;
        this.currency = currency.trim().toUpperCase(Locale.ROOT);
    }

    public static Money ofCents(long cents, String currency) {
        return new Money(cents, (currency == null || currency.isBlank()) ? "CNY" : currency);
    }

    public static Money cny(long cents) {
        return new Money(cents, "CNY");
    }

    public long cents() { return cents; }
    public String currency() { return currency; }
    public boolean isPositive() { return cents > 0; }

    public Money add(Money other) {
        requireSameCurrency(other);
        return new Money(Math.addExact(this.cents, other.cents), this.currency);
    }

    public Money subtract(Money other) {
        requireSameCurrency(other);
        return new Money(Math.subtractExact(this.cents, other.cents), this.currency);
    }

    public String toYuanString() {
        return String.format(Locale.ROOT, "%.2f", cents / 100.0);
    }

    private void requireSameCurrency(Money other) {
        if (other == null || !this.currency.equals(other.currency)) {
            throw TradeException.badRequest("CURRENCY_MISMATCH", "不支持跨币种运算");
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Money money)) return false;
        return cents == money.cents && Objects.equals(currency, money.currency);
    }

    @Override
    public int hashCode() { return Objects.hash(cents, currency); }

    @Override
    public String toString() { return currency + " " + toYuanString(); }
}
