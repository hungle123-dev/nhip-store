package com.fashionshop.shared.web;

import com.fashionshop.shared.domain.Money;

/** Money on the wire: {@code {"amount": 2900000, "currency": "VND"}} (docs/engineering/coding-conventions.md 3). */
public record MoneyResponse(long amount, String currency) {

    public static MoneyResponse of(Money money) {
        return new MoneyResponse(money.amount(), Money.CURRENCY);
    }
}
