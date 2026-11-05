package cz.vsb.fei.jat.domain;

import java.math.BigDecimal;

/**
 * Rental prices per copy format. Kept in one place so the rule is easy to change.
 */
public final class PriceList {

    private PriceList() {
    }

    public static BigDecimal priceFor(Format format) {
        return switch (format) {
            case DVD -> new BigDecimal("3.50");
            case BLU_RAY -> new BigDecimal("4.50");
            case VHS -> new BigDecimal("2.00");
        };
    }
}
