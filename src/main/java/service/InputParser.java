package service;

import exception.ValidationException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/** Converts user text into values, with readable errors. */
public final class InputParser {
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

    private InputParser() {
    }

    public static LocalDate date(String text, String field) {
        if (text == null || text.isBlank()) {
            throw new ValidationException(field + " is required (YYYY-MM-DD).");
        }
        try {
            return LocalDate.parse(text.trim(), DATE);
        } catch (DateTimeParseException e) {
            throw new ValidationException(field + " is not a real date. Use YYYY-MM-DD, e.g. "
                    + LocalDate.now() + ".");
        }
    }

    public static LocalDate optionalDate(String text, String field) {
        return text == null || text.isBlank() ? null : date(text, field);
    }
}
