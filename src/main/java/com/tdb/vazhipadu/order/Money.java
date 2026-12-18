package com.tdb.vazhipadu.order;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Rupee amounts are always held to the paisa: scale 2, half-up. */
final class Money {

    static final BigDecimal ZERO = of(BigDecimal.ZERO);

    private Money() {
    }

    static BigDecimal of(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }
}
