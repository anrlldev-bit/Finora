# Finora

## 1. Project overview

Finora is a native desktop application for personal finance: income, expenses, budgets, savings goals and monthly reports. It was built as an Object-Oriented Programming final examination project. All data is stored locally in SQLite.

## 2. Features

| Screen | What it does |
|---|---|
| Landing | Start page with a product preview |
| Log in / Sign up | Local accounts protected by a password, each with its own data |
| Dashboard | Four summary cards with month-over-month change, income and expense lines, expense donut, recent transactions, budget overview, quick actions, period filter (month, custom range, all time) |
| Transactions | Totals, search, filters by type, category and date, sorting, calendar date pickers, table with edit and delete actions |
| Budgets | Allocated, spent and remaining; overall and category budgets with Safe / Warning / Exceeded status |
| Savings Goals | Totals, active and completed goals, goal cards, contributions |
| Financial Reports | Month and year filter, monthly comparison, income vs expense bars, category donut, spending trend, savings analysis, CSV export |
| Categories | Create, edit, delete and reassign categories with icon and colour |
| Settings | Name, currency, light/dark mode, warning threshold, over-budget confirmation, payment methods |

The sidebar holds the account and **Log out**, which returns to the landing page; the password is needed to get back in.

**Accounts.** `app/Accounts` keeps one database file per account: the first uses `finora.db` (including records made before accounts existed), later ones go to `accounts/account-N.db` next to it. Accounts are identified by name.

**About the password.** Only a salted PBKDF2-HMAC-SHA256 hash is stored (`service/AuthService`). It controls access through the application but does **not** encrypt `finora.db`, and there is no password recovery. A database from an earlier version is upgraded in place: records are kept and a password is created on first start.

 The header has the month selector, notifications (budget alerts and goal deadlines), theme toggle and avatar.

### Design system

Shared tokens (colour, type, spacing, radius, sizes) live in `view/Theme.java`. Reusable components: `SummaryCard`, `FinancialChartCard`, `TransactionTable`, `BudgetProgressCard`, `SavingsGoalCard`, `NavigationSidebar`, `TopNavigation`, `PrimaryButton`, `IconButton`, `ModalDialog`, `FilterDropdown`, `EmptyState`, `ToastNotification`, all built on the `Card` surface and the layout managers in `Layouts`.

To keep the project at 53 source files, small helper types live as static nested classes next to the class they belong to: `Money.Currency`, `Budget.BudgetStatus`, `Transaction.TransactionFactory`, `Transaction.TransactionFilter`, `BudgetService.BudgetProgress`, `BudgetService.NotificationService`, `TransactionService.InputParser`, `Theme.Icons`, `Ui.Layouts` and the small controls in `Ui`, the card types and `Charts` in `Card`, `ModalDialog.ToastNotification`, `ModalDialog.TransactionDialog`, `MainFrame.BasePanel`, `MainFrame.NavigationSidebar`, `MainFrame.TopNavigation`, `AuthPanel.LandingPanel` and `TransactionPanel.TransactionTable`.

Rules worth knowing:

- **Total balance** = all income minus all expenses.
- **Savings** is money reserved inside that balance. A contribution cannot exceed *available balance* = balance − savings. Deleting a goal releases the money.
- **Budget status**: Exceeded when spending is more than the limit; Warning from the threshold (default 80%) up to the limit; otherwise Safe.
- **Currency** changes symbol and number format only. Amounts are not converted.
- **Amount input** follows the currency: IDR `1.250.000,50`, USD `1,250,000.50`. Ambiguous input such as `1.5` in IDR is rejected, not guessed.
- Deleting a category that transactions use requires choosing a replacement. Its budgets are removed.

## 3. Technology stack

Java 17+ (developed on JDK 21), Swing, Maven, SQLite through JDBC (`sqlite-jdbc` 3.46.1.3), JFreeChart 1.5.5, FlatLaf 3.5.4, Inter font (`flatlaf-fonts-inter` 4.1, SIL Open Font License), JUnit 5.

## 4. Installation

1. Install JDK 17 or newer.
2. Install Maven 3.8+, or open the folder in IntelliJ IDEA, which bundles Maven.
3. The first build downloads dependencies, so it needs an internet connection.

## 5. How to run

```powershell
mvn clean package
```

```powershell
java --enable-native-access=ALL-UNNAMED -jar target/finora-1.0.0.jar
```

In IntelliJ IDEA: open the folder, wait for Maven import, run `app.Main`.

The database is created at `~/.finora/finora.db`. To use another file (for example for a clean demonstration):

```powershell
java "-Dfinora.db=demo.db" -jar target/finora-1.0.0.jar
```

### Tests

```powershell
mvn test
```

```powershell
mvn test "-Dfinora.uitest=true"
```

The first command runs the service and domain tests: CRUD, calculations, exceptions, polymorphism and persistence after restart. The second also clicks through every screen of the real GUI and regenerates the screenshots. Both use temporary databases.

## 6. Database structure

Money is stored as integer cents, dates as ISO `YYYY-MM-DD` text. Foreign keys are enabled.

| Table | Columns | Notes |
|---|---|---|
| `users` | id PK, name, currency, dark_mode, warning_threshold, confirm_over_budget, password_hash, password_salt | one local user |
| `categories` | id PK, name, type, icon, color | unique (name, type) |
| `payment_methods` | id PK, name | unique name |
| `transactions` | id PK, title, amount_cents, type, category_id FK, payment_method_id FK, date, description | `ON DELETE RESTRICT` |
| `budgets` | id PK, month, category_id FK nullable, limit_cents | NULL category = overall; unique per month and category |
| `savings_goals` | id PK, name, target_cents, deadline, description | unique name |
| `savings_contributions` | id PK, goal_id FK, amount_cents, date | `ON DELETE CASCADE`; current amount = their sum |

A new installation receives 6 income categories, 9 expense categories and 5 payment methods, and no financial records. All SQL values go through `PreparedStatement`. `DatabaseManager.inTransaction` makes multi-step writes atomic (first-run setup, category reassignment and delete, goal with initial amount).

## 7. OOP implementation

### Abstraction: abstract class

`model.Transaction` holds the shared state and validation and declares two abstract methods:

```java
public abstract String getTransactionType();
public abstract BigDecimal calculateBalanceImpact();
```

It cannot be instantiated, because "a transaction" with no direction has no balance effect.

### Inheritance

```
Transaction (abstract)
├── Income    impact = +amount
└── Expense   impact = -amount
```

`BasePanel` is a second hierarchy: all seven screens extend it and override `refresh()`.

### Polymorphism

`Wallet` processes any collection through the `Transaction` type, with no `instanceof` and no type check:

```java
for (Transaction transaction : transactions) {
    balance = balance.add(transaction.calculateBalanceImpact());
}
```

The application executes this path for every total it shows: `SQLiteTransactionRepository.map` asks `TransactionFactory` for the correct subclass, and the dashboard, reports, budgets and savings all sum through `Wallet`. The test `polymorphismDrivesBalance` verifies it.

### Interfaces

- `Exportable` (`exportToCSV`, `getExportFileName`) is implemented by `FinancialReport`. `ReportService.export` accepts any `Exportable`.
- `FinancialCalculation` is implemented by `Wallet`.
- Six repository interfaces describe persistence.

### Encapsulation

Domain fields are `private`. Setters validate (`Transaction.setAmount`, `User.setWarningThreshold`, `Category.setColor`). State changes with rules go through methods: `SavingsGoal.contribute` refuses to pass the target. Collections are copied on the way in and out.

## 8. Domain classes and responsibilities

| Class | Responsibility |
|---|---|
| `User` | Profile and preferences |
| `Transaction` | Common data and validation of a money movement |
| `Income`, `Expense` | Direction of the balance impact |
| `Category` | Name, type, icon, colour; usable as a `HashMap` key |
| `PaymentMethod` | How money was paid or received |
| `Budget` | Monthly or category limit and status rule |
| `SavingsGoal` | Target, progress and contribution rule |
| `Wallet` | Totals, balance and per-category spending |
| `FinancialReport` | One month's data and its CSV form |
| `TransactionFactory` | Creates a subclass from its stored type code |
| `Currency`, `Money` | Formatting, parsing and amount rules |

Layers:

| Package | Responsibility |
|---|---|
| `view` | Swing screens; event handlers collect input and call services |
| `service` | Business rules and use cases |
| `interfaces` | Contracts between layers |
| `repository` | SQL and row mapping |
| `database` | Connection, schema, transactions |
| `model` | Domain objects |
| `exception` | Application errors |
| `app` | Startup and wiring |

Screens may read domain objects (for example summing a visible list with `Wallet`), but rules that change data live in services and the model.

## 9. Class relationships

Full diagram: [`docs/finora-class-diagram.puml`](docs/finora-class-diagram.puml) (render with the PlantUML IDE plugin).

- **Inheritance**: `Income`, `Expense` extend `Transaction`; screens extend `BasePanel`.
- **Realisation**: `Wallet` → `FinancialCalculation`, `FinancialReport` → `Exportable`, `SQLite*Repository` → repository interfaces.
- **Association**: every `Transaction` has one `Category` and one `PaymentMethod`; a `Budget` has zero or one `Category`.
- **Aggregation**: `Wallet` and `FinancialReport` hold collections of transactions.
- **Composition**: `FinancialReport` owns its `Wallet`; `AppContext` owns the services.
- **Dependency**: services depend on repository interfaces.

## 10. SOLID principles

**Single Responsibility.** `TransactionService` handles transaction operations, `BudgetService` budget rules, `ReportService` report generation and export, `SQLiteTransactionRepository` persistence, `DatabaseManager` the connection, `Charts` chart drawing.

**Open/Closed.** To add a type, extend `Transaction` and call `TransactionFactory.register`. `Wallet`, the repository, filters and type drop-downs pick it up unchanged, and the `type` column has no `CHECK` list. The test `newTransactionTypeNeedsNoProcessingChange` demonstrates this. A new type would still need categories of that type created in Settings.

**Liskov Substitution.** `Income` and `Expense` can be used wherever a `Transaction` is expected; neither adds preconditions or throws where the base does not.

**Interface Segregation.** `Exportable`, `FinancialCalculation` and one small repository interface per aggregate, so no class implements methods it does not need.

**Dependency Inversion.** Service constructors take interfaces:

```java
public TransactionService(TransactionRepository repository, UserRepository users,
                          BudgetService budgetService)
```

Only `app.AppContext` names the SQLite classes, so storage can be replaced there.

## 11. Exception handling

All extend the unchecked `FinoraException`, whose message is shown to the user.

| Exception | Raised when |
|---|---|
| `BudgetExceededException` | Expense would pass a budget; the UI asks whether to save anyway |
| `ValidationException` | Any invalid input or rule: missing title, wrong amount, bad date, duplicate name, contribution above the balance, deleting a used category |
| `DataAccessException` | Database cannot be opened, read or written |

`Ui.run` and `ModalDialog` catch these. Dialogs stay open so input is not lost. An uncaught-exception handler in `Main` shows a dialog for anything unexpected.

## 12. Collection Framework usage

| Collection | Where | Why |
|---|---|---|
| `ArrayList<Transaction>` | `Wallet`, `FinancialReport`, repository results | Ordered, dynamic list |
| `HashMap<Category, BigDecimal>` | `Wallet.expensesByCategory` | Totals per category with `merge` |
| `HashMap<String, Budget>` | `BudgetService.lookup` | Find a budget by `month:category` |
| `List<SavingsGoal>` | `SavingsService.findAll` | Goal cards and reports |
| `LinkedHashMap` | `TransactionFactory`, `MainFrame` | Registry and screens in insertion order |
| `List<Map.Entry<..>>` with `Comparator` | `FinancialReport.getTopSpending` | Highest spending first |

`BigDecimal` is used instead of `double` so money never loses precision.

## 13. Screenshots

The data shown is sample data created by the GUI test in a temporary database.

| | |
|---|---|
| ![Landing](docs/screenshots/00-landing.png) | ![Log in](docs/screenshots/00-login.png) |
| ![Dashboard](docs/screenshots/01-dashboard.png) | ![Transactions](docs/screenshots/02-transactions.png) |
| ![Budgets](docs/screenshots/03-budgets.png) | ![Savings goals](docs/screenshots/04-savings.png) |
| ![Reports](docs/screenshots/05-reports.png) | ![Categories](docs/screenshots/06-categories.png) |
| ![Settings](docs/screenshots/07-settings.png) | ![Dashboard, dark](docs/screenshots/10-dashboard-dark.png) |
