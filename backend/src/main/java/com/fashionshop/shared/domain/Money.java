package com.fashionshop.shared.domain;

/**
 * An amount of Vietnamese đồng. VND has no minor unit, so the amount is a whole number (BR-01).
 * Money is never negative: discounts are positive amounts that are subtracted, and a total that
 * would go below zero is a business decision, made explicitly with {@link #minusOrZero(Money)} (BR-03).
 */
public record Money(long amount) implements Comparable<Money> {

    public static final String CURRENCY = "VND";
    public static final Money ZERO = new Money(0);

    public Money {
        if (amount < 0) {
            throw new IllegalArgumentException("Money cannot be negative: " + amount);
        }
    }

    public static Money of(long amount) {
        return amount == 0 ? ZERO : new Money(amount);
    }

    public Money plus(Money other) {
        return new Money(Math.addExact(amount, other.amount));
    }

    /** Subtracts and fails when the result would be negative: use it where that would be a bug. */
    public Money minus(Money other) {
        return new Money(Math.subtractExact(amount, other.amount));
    }

    /** Subtracts and stops at zero: use it where a rule says the result is never negative (BR-03). */
    public Money minusOrZero(Money other) {
        return other.amount >= amount ? ZERO : new Money(amount - other.amount);
    }

    public Money times(int quantity) {
        if (quantity < 0) {
            throw new IllegalArgumentException("Quantity cannot be negative: " + quantity);
        }
        return new Money(Math.multiplyExact(amount, quantity));
    }

    public boolean isZero() {
        return amount == 0;
    }

    public boolean isLessThan(Money other) {
        return amount < other.amount;
    }

    public boolean isGreaterThan(Money other) {
        return amount > other.amount;
    }

    @Override
    public int compareTo(Money other) {
        return Long.compare(amount, other.amount);
    }

    @Override
    public String toString() {
        return amount + " " + CURRENCY;
    }
}
