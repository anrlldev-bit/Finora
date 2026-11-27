package model;

import exception.InvalidAmountException;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Shared rules for monetary values (two decimals, stored as integer cents). */
public final class Money {
    public static final BigDecimal MAX = new BigDecimal("1000000000000");

    private Money() {
    }

    public static BigDecimal requirePositive(BigDecimal value, String field) {
        if (value == null) {
            throw new InvalidAmountException(field + " is required.");
        }
        if (value.signum() <= 0) {
            throw new InvalidAmountException(field + " must be greater than zero.");
        }
        if (value.compareTo(MAX) > 0) {
            throw new InvalidAmountException(field + " is too large.");
        }
        if (value.stripTrailingZeros().scale() > 2) {
            throw new InvalidAmountException(field + " can have at most two decimals.");
        }
        return value.setScale(2, RoundingMode.UNNECESSARY);
    }

    public static long toCents(BigDecimal value) {
        return value.movePointRight(2).longValueExact();
    }

    public static BigDecimal fromCents(long cents) {
        return BigDecimal.valueOf(cents, 2);
    }

    /** part / whole as a percentage; 0 when whole is not positive. */
    public static double percent(BigDecimal part, BigDecimal whole) {
        if (whole == null || whole.signum() <= 0) {
            return 0;
        }
        return part.doubleValue() * 100.0 / whole.doubleValue();
    }
}
