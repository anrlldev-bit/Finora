package model;

import exception.InvalidTransactionException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Registry of transaction types. A new type is added by writing a subclass of
 * Transaction and registering it; processing code does not change.
 */
public final class TransactionFactory {
    private static final Map<String, Supplier<Transaction>> TYPES = new LinkedHashMap<>();

    static {
        register(Income.TYPE, Income::new);
        register(Expense.TYPE, Expense::new);
    }

    private TransactionFactory() {
    }

    public static void register(String type, Supplier<Transaction> constructor) {
        TYPES.put(type, constructor);
    }

    public static Transaction create(String type) {
        Supplier<Transaction> constructor = TYPES.get(type);
        if (constructor == null) {
            throw new InvalidTransactionException("Unknown transaction type: " + type);
        }
        return constructor.get();
    }

    public static List<String> types() {
        return new ArrayList<>(TYPES.keySet());
    }
}
