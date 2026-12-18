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
 * Data dasar setiap pergerakan uang. Subclass menentukan pengaruhnya terhadap saldo, sehingga
 * pemanggil tidak perlu mengetahui jenis konkretnya.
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

    /** Kode tetap yang disimpan di database, misalnya INCOME. */
    public abstract String getTransactionType();

    /** Pengaruh transaksi ini terhadap saldo, lengkap dengan tandanya (plus atau minus). */
    public abstract BigDecimal calculateBalanceImpact();

    /** Memeriksa bahwa semua kolom wajib sudah terisi dan saling sesuai. */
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

    /** Kriteria pencarian; nilai null berarti "semua". */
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
     * Daftar jenis transaksi. Jenis baru ditambahkan dengan membuat subclass Transaction lalu
     * mendaftarkannya; kode pemrosesan tidak perlu diubah.
     */
    public final static class TransactionFactory {
        private static final Map<String, Supplier<Transaction>> TYPES = new LinkedHashMap<>();

        static {
            register(Income.TYPE, Income::new);
            register(Expense.TYPE, Expense::new);
        }

        private TransactionFactory() {
        }

        /** Mendaftarkan jenis transaksi baru beserta cara membuatnya. */
        public static void register(String type, Supplier<Transaction> constructor) {
            TYPES.put(type, constructor);
        }

        /** Membuat objek sesuai kode jenis, misalnya INCOME menghasilkan Income. */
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
