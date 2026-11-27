package model;

import exception.InvalidAmountException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Display currency. It controls symbol and separators only; stored amounts are
 * never converted.
 */
public enum Currency {
    IDR("Rp ", '.', ',', 0),
    USD("$", ',', '.', 2),
    EUR("€", '.', ',', 2),
    SGD("S$", ',', '.', 2),
    GBP("£", ',', '.', 2),
    JPY("¥", ',', '.', 0);

    private final String symbol;
    private final char grouping;
    private final char decimal;
    private final int minimumDecimals;

    Currency(String symbol, char grouping, char decimal, int minimumDecimals) {
        this.symbol = symbol;
        this.grouping = grouping;
        this.decimal = decimal;
        this.minimumDecimals = minimumDecimals;
    }

    public String format(BigDecimal value) {
        String sign = value.signum() < 0 ? "-" : "";
        return sign + symbol + number(value.abs(), true);
    }

    /** Text that parse() accepts, used to prefill edit fields. */
    public String formatPlain(BigDecimal value) {
        return number(value, false);
    }

    private String number(BigDecimal value, boolean group) {
        DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(Locale.US);
        symbols.setGroupingSeparator(grouping);
        symbols.setDecimalSeparator(decimal);
        boolean hasFraction = value.remainder(BigDecimal.ONE).signum() != 0;
        int decimals = hasFraction ? 2 : minimumDecimals;
        DecimalFormat format = new DecimalFormat(group ? "#,##0" : "0", symbols);
        format.setMaximumFractionDigits(decimals);
        format.setMinimumFractionDigits(decimals);
        format.setRoundingMode(RoundingMode.HALF_UP);
        return format.format(value);
    }

    public String example() {
        return "1" + grouping + "250" + grouping + "000" + decimal + "50";
    }

    /** Strict parsing: ambiguous separators are rejected instead of guessed. */
    public BigDecimal parse(String text, String field) {
        if (text == null || text.isBlank()) {
            throw new InvalidAmountException(field + " is required.");
        }
        String value = text.trim();
        if (value.startsWith("-")) {
            throw new InvalidAmountException(field + " cannot be negative.");
        }
        String g = Pattern.quote(String.valueOf(grouping));
        String d = Pattern.quote(String.valueOf(decimal));
        if (!value.matches("(\\d{1,3}(" + g + "\\d{3})+|\\d+)(" + d + "\\d{1,2})?")) {
            throw new InvalidAmountException(field + " is not a valid number. Example: " + example());
        }
        String normalised = value.replace(String.valueOf(grouping), "").replace(decimal, '.');
        return Money.requirePositive(new BigDecimal(normalised), field);
    }
}
