package model;

import exception.ValidationException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Aturan bersama untuk nilai uang (dua desimal, disimpan sebagai bilangan bulat dalam satuan sen).
 */
public final class Money {
    public static final BigDecimal MAX = new BigDecimal("1000000000000");

    private Money() {
    }

    /** Memastikan nilai uang lebih dari nol, tidak terlalu besar, dan maksimal dua desimal. */
    public static BigDecimal requirePositive(BigDecimal value, String field) {
        if (value == null) {
            throw new ValidationException(field + " is required.");
        }
        if (value.signum() <= 0) {
            throw new ValidationException(field + " must be greater than zero.");
        }
        if (value.compareTo(MAX) > 0) {
            throw new ValidationException(field + " is too large.");
        }
        if (value.stripTrailingZeros().scale() > 2) {
            throw new ValidationException(field + " can have at most two decimals.");
        }
        return value.setScale(2, RoundingMode.UNNECESSARY);
    }

    /** Mengubah nilai uang menjadi sen untuk disimpan di database. */
    public static long toCents(BigDecimal value) {
        return value.movePointRight(2).longValueExact();
    }

    /** Mengubah sen dari database kembali menjadi nilai uang. */
    public static BigDecimal fromCents(long cents) {
        return BigDecimal.valueOf(cents, 2);
    }

    /** Persentase bagian terhadap keseluruhan; bernilai 0 jika keseluruhan tidak lebih dari nol. */
    public static double percent(BigDecimal part, BigDecimal whole) {
        if (whole == null || whole.signum() <= 0) {
            return 0;
        }
        return part.doubleValue() * 100.0 / whole.doubleValue();
    }

    /**
     * Mata uang tampilan. Hanya mengatur simbol dan pemisah angka; nilai yang tersimpan tidak
     * pernah dikonversi.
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

        /** Format tampilan lengkap dengan simbol mata uang dan pemisah ribuan. */
        public String format(BigDecimal value) {
            String sign = value.signum() < 0 ? "-" : "";
            return sign + symbol + number(value.abs(), true);
        }

        /** Teks yang dapat dibaca oleh parse(), dipakai untuk mengisi awal kolom saat mengedit. */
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

        /** Pembacaan angka yang ketat: pemisah yang ambigu ditolak, bukan ditebak. */
        public BigDecimal parse(String text, String field) {
            if (text == null || text.isBlank()) {
                throw new ValidationException(field + " is required.");
            }
            String value = text.trim();
            if (value.startsWith("-")) {
                throw new ValidationException(field + " cannot be negative.");
            }
            String g = Pattern.quote(String.valueOf(grouping));
            String d = Pattern.quote(String.valueOf(decimal));
            if (!value.matches("(\\d{1,3}(" + g + "\\d{3})+|\\d+)(" + d + "\\d{1,2})?")) {
                throw new ValidationException(field + " is not a valid number. Example: " + example());
            }
            String normalised = value.replace(String.valueOf(grouping), "").replace(decimal, '.');
            return Money.requirePositive(new BigDecimal(normalised), field);
        }
    }
}
