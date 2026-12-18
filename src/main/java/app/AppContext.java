package app;

import database.DatabaseManager;
import interfaces.SavingsRepository;
import interfaces.TransactionRepository;
import interfaces.UserRepository;
import java.nio.file.Path;
import repository.SQLiteBudgetRepository;
import repository.SQLiteCategoryRepository;
import repository.SQLitePaymentMethodRepository;
import repository.SQLiteSavingsRepository;
import repository.SQLiteTransactionRepository;
import repository.SQLiteUserRepository;
import service.AuthService;
import service.BudgetService.NotificationService;
import service.BudgetService;
import service.CategoryService;
import service.ReportService;
import service.SavingsService;
import service.SettingsService;
import service.TransactionService;

/** Composition root: satu-satunya tempat yang memilih class repository konkret. */
public class AppContext implements AutoCloseable {
    private final DatabaseManager database;
    private final TransactionService transactions;
    private final CategoryService categories;
    private final BudgetService budgets;
    private final SavingsService savings;
    private final ReportService reports;
    private final SettingsService settings;
    private final NotificationService notifications;
    private final AuthService auth;

    /** Merakit repository dan service; dependensi diberikan lewat konstruktor. */
    public AppContext(Path databaseFile) {
        database = new DatabaseManager(databaseFile);
        TransactionRepository transactionRepository = new SQLiteTransactionRepository(database);
        UserRepository userRepository = new SQLiteUserRepository(database);
        SavingsRepository savingsRepository = new SQLiteSavingsRepository(database);

        budgets = new BudgetService(new SQLiteBudgetRepository(database), transactionRepository,
                userRepository);
        transactions = new TransactionService(transactionRepository, userRepository, budgets);
        categories = new CategoryService(new SQLiteCategoryRepository(database));
        savings = new SavingsService(savingsRepository, transactionRepository, userRepository);
        auth = new AuthService(userRepository);
        notifications = new NotificationService(budgets, savings);
        reports = new ReportService(transactionRepository, savingsRepository);
        settings = new SettingsService(userRepository, new SQLitePaymentMethodRepository(database));
    }

    public TransactionService transactions() {
        return transactions;
    }

    public CategoryService categories() {
        return categories;
    }

    public BudgetService budgets() {
        return budgets;
    }

    public SavingsService savings() {
        return savings;
    }

    public ReportService reports() {
        return reports;
    }

    public SettingsService settings() {
        return settings;
    }

    public NotificationService notifications() {
        return notifications;
    }

    public AuthService auth() {
        return auth;
    }

    @Override
    public void close() {
        database.close();
    }
}
