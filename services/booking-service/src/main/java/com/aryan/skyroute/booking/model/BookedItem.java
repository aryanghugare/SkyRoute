package com.aryan.skyroute.booking.model;

import java.math.BigDecimal;

/** A meal or an extra with the price it was sold for. */
public record BookedItem(Kind kind, Long offerId, String name, int quantity, BigDecimal unitPrice) {

    public enum Kind { MEAL, EXTRA }

    public BigDecimal total() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
