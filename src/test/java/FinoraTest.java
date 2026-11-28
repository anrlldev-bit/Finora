import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.Accounts;
import app.AppContext;
import exception.BudgetExceededException;
import exception.CategoryInUseException;
import exception.DataAccessException;
import exception.DuplicateDataException;
import exception.InsufficientBalanceException;
import exception.InvalidAmountException;
import exception.InvalidTransactionException;
import exception.ValidationException;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import model.BudgetStatus;
import model.Category;
import model.Currency;
import model.Expense;
import model.FinancialReport;
import model.Income;
import model.PaymentMethod;
import model.SavingsGoal;
import model.Transaction;
import model.TransactionFactory;
import model.TransactionFilter;
import model.Wallet;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import service.TransactionService;

/** Every test uses its own temporary database; the user's data is never touched. */
class FinoraTest {
    @TempDir
    Path directory;

    private AppContext app;
    private final LocalDate today = LocalDate.now();
    private final YearMonth month = YearMonth.now();

    @BeforeEach
    void open() {
        app = new AppContext(directory.resolve("test.db"));
    }

    @AfterEach
    void close() {
        app.close();
    }

    private Category category(String name) {
        return app.categories().findAll().stream().filter(c -> c.getName().equals(name))
                .findFirst().orElseThrow();
    }

    private PaymentMethod cash() {
        return app.settings().paymentMethods().get(0);
    }

    private Transaction build(String type, String title, String amount, String categoryName) {
        return app.transactions().build(0, new TransactionService.Form(type, title, amount,
                category(categoryName), today.toString(), cash(), ""));
    }

    private Transaction add(String type, String title, String amount, String categoryName) {
        return app.transactions().save(build(type, title, amount, categoryName), true);
    }

    private static void money(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual), "expected " + expected + " got " + actual);
    }

    @Test
    void newInstallationHasDefaultsAndNoRecords() {
        assertEquals(6, app.categories().findByType(Income.TYPE).size());
        assertEquals(9, app.categories().findByType(Expense.TYPE).size());
        assertEquals(5, app.settings().paymentMethods().size());
        assertTrue(app.transactions().findAll().isEmpty());
        assertTrue(app.savings().findAll().isEmpty());
    }

    @Test
    void polymorphismDrivesBalance() {
        add(Income.TYPE, "Pay", "1.000.000", "Salary");
        add(Expense.TYPE, "Lunch", "250.000,50", "Food");
        List<Transaction> all = app.transactions().findAll();
        assertTrue(all.stream().anyMatch(t -> t instanceof Income));
        assertTrue(all.stream().anyMatch(t -> t instanceof Expense));
        BigDecimal sum = all.stream().map(Transaction::calculateBalanceImpact)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        money("749999.50", sum);
        Wallet wallet = new Wallet(all);
        money("1000000", wallet.calculateTotalIncome());
        money("250000.50", wallet.calculateTotalExpense());
        money("749999.50", wallet.calculateBalance());
    }

    /** Open/closed: a new type works with Wallet without changing it. */
    @Test
    void newTransactionTypeNeedsNoProcessingChange() {
        class Fee extends Transaction {
            @Override
            public String getTransactionType() {
                return "FEE";
            }

            @Override
            public BigDecimal calculateBalanceImpact() {
                return getAmount().negate();
            }
        }
        Transaction fee = new Fee();
        fee.setAmount(new BigDecimal("10"));
        money("-10", new Wallet(List.of(fee)).calculateBalance());
        TransactionFactory.register("FEE_TEST", Fee::new);
        assertInstanceOf(Fee.class, TransactionFactory.create("FEE_TEST"));
    }

    @Test
    void transactionCrudSearchAndFilter() {
        Transaction t = add(Expense.TYPE, "Bus 100%", "5.000", "Transportation");
        add(Income.TYPE, "Pay", "100.000", "Salary");

        Transaction edited = app.transactions().build(t.getId(), new TransactionService.Form(
                Expense.TYPE, "Train", "7.500", category("Transportation"), today.toString(), cash(), "city"));
        app.transactions().save(edited, true);

        assertEquals(1, search("train", null, null).size());
        assertEquals(1, search("CITY", null, null).size());
        assertEquals(0, search("%", null, null).size());
        assertEquals(1, search(null, Income.TYPE, null).size());
        money("7500", search(null, null, category("Transportation")).get(0).getAmount());
        assertTrue(app.transactions().search(TransactionFilter.between(today.plusDays(1), null)).isEmpty());
        assertThrows(ValidationException.class, () -> app.transactions().search(
                TransactionFilter.between(today, today.minusDays(1))));

        app.transactions().delete(t.getId());
        assertEquals(1, app.transactions().findAll().size());
        assertThrows(InvalidTransactionException.class, () -> app.transactions().save(edited, true));
    }

    private List<Transaction> search(String keyword, String type, Category category) {
        return app.transactions().search(app.transactions().filter(keyword, type, category, "", ""));
    }

    @Test
    void invalidInputIsRejected() {
        for (String bad : new String[]{"", "-5", "0", "abc", "1.5", "1,234", "99999999999999999"}) {
            assertThrows(InvalidAmountException.class, () -> build(Expense.TYPE, "x", bad, "Food"), bad);
        }
        assertThrows(InvalidTransactionException.class, () -> build(Expense.TYPE, "  ", "5", "Food"));
        assertThrows(InvalidTransactionException.class, () -> build(Expense.TYPE, "x", "5", "Salary"));
        for (String date : new String[]{"", "2026-02-30", "tomorrow"}) {
            assertThrows(ValidationException.class, () -> app.transactions().build(0,
                    new TransactionService.Form(Expense.TYPE, "x", "5", category("Food"), date, cash(), "")));
        }
        assertThrows(InvalidTransactionException.class, () -> app.transactions().build(0,
                new TransactionService.Form(Expense.TYPE, "x", "5", null, today.toString(), cash(), "")));
        money("1250000.50", Currency.IDR.parse("1.250.000,50", "a"));
        money("1250000.50", Currency.USD.parse("1,250,000.50", "a"));
        assertThrows(DataAccessException.class, () -> {
            Path junk = Files.writeString(directory.resolve("junk.db"), "not a database".repeat(100));
            new AppContext(junk);
        });
    }

    @Test
    void categoryRules() {
        app.categories().save(0, "Pets", Expense.TYPE, "●", "#112233");
        assertThrows(DuplicateDataException.class,
                () -> app.categories().save(0, "pets", Expense.TYPE, "●", "#112233"));
        add(Expense.TYPE, "Vet", "9.000", "Pets");
        Category pets = category("Pets");
        assertThrows(CategoryInUseException.class, () -> app.categories().delete(pets, null));
        assertThrows(ValidationException.class, () -> app.categories().delete(pets, category("Salary")));
        assertThrows(ValidationException.class,
                () -> app.categories().save(pets.getId(), "Pets", Income.TYPE, "●", "#112233"));
        app.categories().save(pets.getId(), "Animals", Expense.TYPE, "★", "#445566");
        app.categories().delete(category("Animals"), category("Food"));
        assertEquals("Food", app.transactions().findAll().get(0).getCategory().getName());
    }

    @Test
    void paymentMethodRules() {
        app.settings().savePaymentMethod(0, "Voucher");
        assertThrows(DuplicateDataException.class, () -> app.settings().savePaymentMethod(0, "voucher"));
        add(Expense.TYPE, "x", "1.000", "Food");
        assertThrows(ValidationException.class, () -> app.settings().deletePaymentMethod(cash()));
        app.settings().deletePaymentMethod(app.settings().paymentMethods().get(5));
        assertEquals(5, app.settings().paymentMethods().size());
    }

    @Test
    void budgetProgressStatusAndWarnings() {
        app.budgets().createBudget(month, null, "100.000");
        app.budgets().createBudget(month, category("Food"), "50.000");
        assertThrows(DuplicateDataException.class, () -> app.budgets().createBudget(month, null, "1"));

        add(Expense.TYPE, "a", "30.000", "Food");
        assertEquals(BudgetStatus.SAFE, app.budgets().progress(month).get(0).status());
        Transaction b = add(Expense.TYPE, "b", "10.000", "Food");
        assertEquals(BudgetStatus.WARNING, app.budgets().progress(month).get(1).status());
        money("60000", app.budgets().progress(month).get(0).remaining());

        Transaction over = build(Expense.TYPE, "c", "20.000", "Food");
        assertThrows(BudgetExceededException.class, () -> app.transactions().save(over, false));
        assertEquals(2, app.transactions().findAll().size());
        app.transactions().save(over, true);
        assertEquals(BudgetStatus.EXCEEDED, app.budgets().progress(month).get(1).status());

        // Lowering an existing expense must not be blocked or double counted.
        app.transactions().save(app.transactions().build(b.getId(), new TransactionService.Form(
                Expense.TYPE, "b", "1.000", category("Food"), today.toString(), cash(), "")), false);

        app.budgets().updateLimit(app.budgets().progress(month).get(1).budget(), "80.000");
        assertEquals(BudgetStatus.SAFE, app.budgets().progress(month).get(1).status());
        app.budgets().delete(app.budgets().progress(month).get(1).budget());
        assertEquals(1, app.budgets().lookup(month).size());
    }

    @Test
    void savingsContributionRules() {
        add(Income.TYPE, "Pay", "100.000", "Salary");
        String deadline = today.plusMonths(3).toString();
        app.savings().create("Laptop", "500.000", "20.000", deadline, "");
        assertThrows(DuplicateDataException.class,
                () -> app.savings().create("laptop", "1.000", "", deadline, ""));
        assertThrows(ValidationException.class,
                () -> app.savings().create("Old", "1.000", "", today.minusDays(1).toString(), ""));
        SavingsGoal goal = app.savings().findAll().get(0);
        app.savings().contribute(goal, "30.000");
        goal = app.savings().findAll().get(0);
        money("50000", goal.getCurrentAmount());
        money("450000", goal.getRemainingAmount());
        assertEquals(10.0, goal.getProgressPercent(), 0.001);
        money("50000", app.savings().availableBalance());

        SavingsGoal current = goal;
        assertThrows(InsufficientBalanceException.class, () -> app.savings().contribute(current, "60.000"));
        assertThrows(InvalidAmountException.class, () -> app.savings().contribute(current, "0"));
        assertThrows(InvalidAmountException.class, () -> app.savings().contribute(current, "999.000"));
        assertThrows(InvalidAmountException.class,
                () -> app.savings().update(current, "Laptop", "10.000", deadline, ""));
        app.savings().update(current, "Notebook", "50.000", deadline, "d");
        assertTrue(app.savings().findAll().get(0).isCompleted());
        app.savings().delete(current);
        money("0", app.savings().totalSaved());
        money("100000", app.savings().availableBalance());
    }

    @Test
    void reportAndCsvExport() throws IOException {
        add(Income.TYPE, "Pay", "100.000", "Salary");
        add(Expense.TYPE, "=HYPERLINK(\"x\")", "40.000", "Food");
        add(Expense.TYPE, "b, \"quoted\"", "10.000", "Bills");
        FinancialReport report = app.reports().monthlyReport(month);
        money("50000", report.getNet());
        assertEquals("Food", report.getTopSpending().get(0).getKey().getName());
        money("50000", app.reports().cumulativeSpending(report).get(month.lengthOfMonth() - 1).getValue());
        money("100000", app.reports().monthlyTotals(month, 6).get(5).income());

        Path file = directory.resolve(report.getExportFileName());
        app.reports().export(report, file);
        String csv = Files.readString(file);
        assertTrue(csv.contains("\"'=HYPERLINK(\"\"x\"\")\""));
        assertTrue(csv.contains("\"b, \"\"quoted\"\"\""));
        assertTrue(csv.contains("\"-40000.00\""));
        assertTrue(report.getExportFileName().endsWith(".csv"));
    }

    @Test
    void passwordGate() {
        char[] password = "test-pass-1".toCharArray();
        assertTrue(!app.auth().hasAccount());
        assertThrows(ValidationException.class, () -> app.auth().register("A", "abc".toCharArray(),
                "abc".toCharArray()));
        assertThrows(ValidationException.class, () -> app.auth().register("A", password,
                "different".toCharArray()));
        assertTrue(!app.auth().hasAccount());
        app.auth().register("Sari", password, password);
        assertEquals("Sari", app.settings().user().getName());
        app.close();
        app = new AppContext(directory.resolve("test.db"));
        app.auth().login(password);
        assertThrows(ValidationException.class, () -> app.auth().login("wrong-pass".toCharArray()));
        assertThrows(ValidationException.class, () -> app.auth().register("B", password, password));
        char[] next = "test-pass-2".toCharArray();
        app.auth().changePassword(password, next, next);
        assertThrows(ValidationException.class, () -> app.auth().login(password));
        app.auth().login(next);
    }

    @Test
    void accountsAreSeparate() throws Exception {
        char[] one = "test-pass-1".toCharArray();
        char[] two = "test-pass-2".toCharArray();
        add(Income.TYPE, "Before accounts", "5.000", "Salary");
        app.close();
        try (Accounts accounts = new Accounts(directory.resolve("test.db"))) {
            assertTrue(!accounts.any());
            assertThrows(ValidationException.class, () -> accounts.login("Sari", one));
            // The first account takes over the records that already exist.
            assertEquals(1, accounts.register("Sari", one, one).transactions().findAll().size());
            assertThrows(DuplicateDataException.class, () -> accounts.register("sari", two, two));
            assertThrows(ValidationException.class, () -> accounts.register("Budi", two, one));
            assertTrue(Files.notExists(directory.resolve("accounts").resolve("account-2.db")));
            assertTrue(accounts.register("Budi", two, two).transactions().findAll().isEmpty());
            assertThrows(ValidationException.class, () -> accounts.login("Budi", one));
            assertThrows(ValidationException.class, () -> accounts.login("Nobody", one));
            assertEquals(1, accounts.login("SARI", one).transactions().findAll().size());
            assertTrue(accounts.login("Budi", two).transactions().findAll().isEmpty());
        }
        app = new AppContext(directory.resolve("test.db"));
    }

    @Test
    void oldDatabaseIsUpgradedWithoutLosingData() throws Exception {
        Path old = directory.resolve("old.db");
        try (var c = java.sql.DriverManager.getConnection("jdbc:sqlite:" + old);
             var s = c.createStatement()) {
            s.execute("CREATE TABLE users (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL,"
                    + " currency TEXT NOT NULL, dark_mode INTEGER NOT NULL DEFAULT 0,"
                    + " warning_threshold INTEGER NOT NULL DEFAULT 80,"
                    + " confirm_over_budget INTEGER NOT NULL DEFAULT 1)");
            s.execute("INSERT INTO users(name, currency) VALUES ('Lama', 'IDR')");
            s.execute("CREATE TABLE categories (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL,"
                    + " type TEXT NOT NULL, icon TEXT NOT NULL, color TEXT NOT NULL, UNIQUE (name, type))");
            s.execute("INSERT INTO categories(name, type, icon, color) VALUES ('Food', 'EXPENSE', '☕', '#F97316')");
        }
        try (AppContext upgraded = new AppContext(old)) {
            assertEquals("Lama", upgraded.settings().user().getName());
            assertTrue(!upgraded.auth().hasAccount());
            assertEquals("food", upgraded.categories().findAll().get(0).getIcon());
        }
    }

    @Test
    void everythingPersistsAfterRestart() {
        add(Income.TYPE, "Pay", "100.000", "Salary");
        add(Expense.TYPE, "Food", "1.000", "Food");
        app.budgets().createBudget(month, null, "70.000");
        app.savings().create("Trip", "90.000", "5.000", today.plusDays(9).toString(), "d");
        app.settings().savePreferences("Sari", Currency.USD, true, 90, false);
        app.categories().save(0, "Pets", Expense.TYPE, "●", "#112233");

        app.close();
        app = new AppContext(directory.resolve("test.db"));

        money("99000", app.transactions().totalBalance());
        money("70000", app.budgets().progress(month).get(0).budget().getLimit());
        money("5000", app.savings().findAll().get(0).getCurrentAmount());
        assertEquals("Sari", app.settings().user().getName());
        assertEquals(Currency.USD, app.settings().user().getCurrency());
        assertTrue(app.settings().user().isDarkMode());
        assertEquals("Pets", category("Pets").getName());
        assertEquals(10, app.categories().findByType(Expense.TYPE).size());
    }
}
