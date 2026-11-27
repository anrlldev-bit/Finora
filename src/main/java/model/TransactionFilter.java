package model;

import java.time.LocalDate;

/** Search criteria; a null field means "any". */
public record TransactionFilter(String keyword, String type, Integer categoryId,
                                LocalDate from, LocalDate to) {
    public static TransactionFilter all() {
        return new TransactionFilter(null, null, null, null, null);
    }

    public static TransactionFilter between(LocalDate from, LocalDate to) {
        return new TransactionFilter(null, null, null, from, to);
    }
}
