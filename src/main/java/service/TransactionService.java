package service;

import exception.ValidationException;
import interfaces.TransactionRepository;
import interfaces.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import model.Category;
import model.PaymentMethod;
import model.Transaction.TransactionFactory;
import model.Transaction.TransactionFilter;
import model.Transaction;
import model.Wallet;

/** Transaction operations. Depends on interfaces, never on SQLite classes. */
public class TransactionService {

    /** Raw values collected by a form; amount and date are still text. */
    public record Form(String type, String title, String amount, Category category, String date,
                       PaymentMethod paymentMethod, String description) {
    }

    private final TransactionRepository repository;
    private final UserRepository users;
    private final BudgetService budgetService;

    public TransactionService(TransactionRepository repository, UserRepository users,
                              BudgetService budgetService) {
        this.repository = repository;
        this.users = users;
        this.budgetService = budgetService;
    }

    /** Turns form text into a validated Transaction subclass. */
    public Transaction build(int id, Form form) {
        Transaction t = TransactionFactory.create(form.type());
        t.setId(id);
        t.setTitle(form.title());
        t.setAmount(users.load().getCurrency().parse(form.amount(), "Amount"));
        t.setCategory(form.category());
        t.setDate(InputParser.date(form.date(), "Date"));
        t.setPaymentMethod(form.paymentMethod());
        t.setDescription(form.description());
        t.validate();
        return t;
    }

    /**
     * Inserts (id 0) or updates a transaction.
     *
     * @param allowOverBudget true once the user has confirmed an over-budget expense
     */
    public Transaction save(Transaction t, boolean allowOverBudget) {
        if (t == null) {
            throw new ValidationException("No transaction to save.");
        }
        t.validate();
        if (!allowOverBudget && users.load().isConfirmOverBudget()) {
            budgetService.ensureWithinBudget(t);
        }
        if (t.getId() == 0) {
            return repository.save(t);
        }
        if (repository.findById(t.getId()).isEmpty()) {
            throw new ValidationException("This transaction no longer exists.");
        }
        repository.update(t);
        return t;
    }

    public void delete(int id) {
        repository.delete(id);
    }

    public List<Transaction> search(TransactionFilter filter) {
        if (filter.from() != null && filter.to() != null && filter.from().isAfter(filter.to())) {
            throw new ValidationException("The start date is after the end date.");
        }
        return repository.find(filter);
    }

    /** Builds a filter from optional date text typed by the user. */
    public TransactionFilter filter(String keyword, String type, Category category,
                                    String from, String to) {
        LocalDate start = InputParser.optionalDate(from, "From date");
        LocalDate end = InputParser.optionalDate(to, "To date");
        return new TransactionFilter(keyword, type, category == null ? null : category.getId(),
                start, end);
    }

    public List<Transaction> findAll() {
        return repository.find(TransactionFilter.all());
    }

    public BigDecimal totalBalance() {
        return new Wallet(findAll()).calculateBalance();
    }

    /** Converts user text into values, with readable errors. */
    public final static class InputParser {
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
}
