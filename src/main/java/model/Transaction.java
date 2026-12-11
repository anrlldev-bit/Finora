package model;

import exception.ValidationException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Common state of every money movement. Subclasses decide what the movement does
 * to the balance, so callers never need to know the concrete type.
 */
public abstract class Transaction {
    public static final LocalDate EARLIEST_DATE = LocalDate.of(2000, 1, 1);

    private int id;
    private String title;
    private BigDecimal amount;
    private Category category;
    private LocalDate date;
    private PaymentMethod paymentMethod;
    private String description = "";

    protected Transaction() {
    }

    /** Stable code stored in the database, for example INCOME. */
    public abstract String getTransactionType();

    /** Signed effect of this transaction on the balance. */
    public abstract BigDecimal calculateBalanceImpact();

    /** Checks that every required field is present and consistent. */
    public void validate() {
        if (title == null) {
            throw new ValidationException("Title is required.");
        }
        if (amount == null) {
            throw new ValidationException("Amount is required.");
        }
        if (category == null) {
            throw new ValidationException("Please choose a category.");
        }
        if (!category.getType().equals(getTransactionType())) {
            throw new ValidationException("Category \"" + category.getName()
                    + "\" cannot be used for this transaction type.");
        }
        if (date == null) {
            throw new ValidationException("Date is required.");
        }
        if (paymentMethod == null) {
            throw new ValidationException("Please choose a payment method.");
        }
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        if (title == null || title.isBlank()) {
            throw new ValidationException("Title is required.");
        }
        if (title.trim().length() > 100) {
            throw new ValidationException("Title must be 100 characters or fewer.");
        }
        this.title = title.trim();
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = Money.requirePositive(amount, "Amount");
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        if (date == null) {
            throw new ValidationException("Date is required.");
        }
        if (date.isBefore(EARLIEST_DATE) || date.isAfter(LocalDate.now().plusYears(1))) {
            throw new ValidationException(
                    "Date must be between 2000-01-01 and one year from today.");
        }
        this.date = date;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        String value = description == null ? "" : description.trim();
        if (value.length() > 500) {
            throw new ValidationException("Description must be 500 characters or fewer.");
        }
        this.description = value;
    }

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

    /**
     * Registry of transaction types. A new type is added by writing a subclass of
     * Transaction and registering it; processing code does not change.
     */
    public final static class TransactionFactory {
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
                throw new ValidationException("Unknown transaction type: " + type);
            }
            return constructor.get();
        }

        public static List<String> types() {
            return new ArrayList<>(TYPES.keySet());
        }
    }
}
