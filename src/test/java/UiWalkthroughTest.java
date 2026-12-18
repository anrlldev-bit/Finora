import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.Accounts;
import app.AppContext;
import java.awt.AWTEvent;
import java.awt.Component;
import java.awt.Container;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.HierarchyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import javax.imageio.ImageIO;
import javax.swing.AbstractButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.MenuSelectionManager;
import javax.swing.SwingUtilities;
import model.Category;
import model.Expense;
import model.Income;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;
import service.TransactionService;
import view.MainFrame;
import view.Theme;

/**
 * Mengeklik GUI Swing yang sebenarnya dengan database sementara. Jalankan dengan: mvn test
 * -Dfinora.uitest=true. Jendela diletakkan di luar layar dan tidak pernah mengambil fokus.
 */
@EnabledIfSystemProperty(named = "finora.uitest", matches = "true")
class UiWalkthroughTest {
    @TempDir
    Path directory;

    private AppContext app;
    private MainFrame frame;
    private Accounts accounts;
    private final List<Throwable> uncaught = new ArrayList<>();

    @Test
    void everyScreenAndButtonWorks() throws Exception {
        keepWindowsOutOfTheWay();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> uncaught.add(e));
        app = new AppContext(directory.resolve("ui.db"));
        edt(() -> {
            Theme.apply(false);
            accounts = new Accounts(directory.resolve("ui.db"));
            frame = new MainFrame(accounts);
            frame.setVisible(true);
        });

        shot("00-landing");
        register();

        // Kondisi kosong
        for (String screen : new String[]{"Transactions", "Budgets", "Savings Goals", "Financial Reports",
                "Categories", "Dashboard"}) {
            nav(screen);
        }

        transactions();
        budgets();
        savings();
        categories();
        settings();
        seedHistory();
        dashboard();
        chrome();
        reports();
        screenshots();

        assertTrue(uncaught.isEmpty(), () -> "Uncaught: " + uncaught);
        edt(frame::dispose);
        accounts.close();
        app.close();
    }

    /** Kata sandi khusus pengujian untuk database sementara. */
    private static final String TEST_PASSWORD = "walkthrough-1";

    private void register() throws Exception {
        click("landingSignUp");
        click("back");
        click("landingStart");
        click("back");
        click("landingLogin");
        type("authName", "Nobody");
        type("authPassword", "whatever-1");
        click("submit");
        assertTrue(find("authName").isShowing()); // akun tidak ada
        click("tab:login");
        click("tab:register");
        type("authName", "");
        click("submit");
        assertTrue(find("authName").isShowing()); // nama kosong ditolak
        type("authName", "Demo Student");
        type("authPassword", TEST_PASSWORD);
        type("authConfirm", "something else");
        click("submit");
        type("authConfirm", TEST_PASSWORD);
        shot("00-register");
        click("submit");
        assertTrue(find("nav:Dashboard").isShowing());
    }

    private void transactions() throws Exception {
        nav("Transactions");
        click("Add transaction");
        select("Type", Income.TYPE);
        type("Title", "Monthly salary");
        type("Amount", "8.500.000");
        selectByText("Category", "Salary");
        press("save");
        assertEquals(1, app.transactions().findAll().size());

        click("Add transaction");
        type("Title", "Groceries");
        type("Amount", "-5");
        press("save");
        assertTrue(dialogText().contains("negative"), dialogText());
        type("Amount", "450.000");
        type("Date", "2026-02-30");
        press("save");
        assertTrue(dialogText().contains("not a real date"), dialogText());
        type("Date", LocalDate.now().toString());
        selectByText("Category", "Food");
        press("save");
        assertEquals(2, app.transactions().findAll().size());

        rowAction("Groceries", "edit");
        type("Title", "Weekly groceries");
        press("save");
        assertTrue(app.transactions().findAll().stream().anyMatch(t -> t.getTitle().equals("Weekly groceries")));

        edt(() -> ((JTextField) find("search")).setText("weekly"));
        assertEquals(1, table().getRowCount());
        click("Clear filters");
        edt(() -> combo("typeFilter").setSelectedItem(Income.TYPE));
        assertEquals(1, table().getRowCount());
        click("Clear filters");
        edt(() -> selectItemByText(combo("categoryFilter"), "Food"));
        assertEquals(1, table().getRowCount());
        click("Clear filters");
        enter("fromFilter", "bad");
        answer("OK");
        enter("fromFilter", LocalDate.now().plusDays(1).toString());
        assertEquals(0, table().getRowCount());
        click("Clear filters");
        selectByText("sort", "Lowest amount");
        assertEquals("Weekly groceries", table().getValueAt(0, 0));
        selectByText("sort", "Highest amount");
        assertEquals("Monthly salary", table().getValueAt(0, 0));
        selectByText("sort", "Newest first");

        click("Add transaction");
        type("Title", "Mistake");
        type("Amount", "1.000");
        press("save");
        clickTrash("Mistake"); // ikon pada kolom Actions
        answer("Cancel");
        assertEquals(3, app.transactions().findAll().size());
        rowAction("Mistake", "delete");
        answer("confirm");
        assertEquals(2, app.transactions().findAll().size());
    }

    private void budgets() throws Exception {
        nav("Budgets");
        click("New budget");
        type("Limit", "5.000.000");
        press("save");
        click("New budget");
        type("Limit", "1");
        press("save");
        assertTrue(dialogText().contains("already exists"), dialogText());
        click("Cancel");
        click("New budget");
        selectByText("Applies to", "Food");
        type("Limit", "500.000");
        press("save");
        assertEquals(2, app.budgets().progress(YearMonth.now()).size());

        nav("Transactions");
        click("Add transaction");
        type("Title", "Dinner out");
        type("Amount", "200.000");
        selectByText("Category", "Food");
        press("save");
        answer("Cancel"); // peringatan anggaran ditolak, form tetap terbuka
        assertEquals(2, app.transactions().findAll().size());
        press("save");
        answer("confirm");
        assertEquals(3, app.transactions().findAll().size());

        nav("Budgets");
        click("Edit"); // kartu pertama adalah anggaran bulanan
        type("Limit", "6.000.000");
        press("save");
        assertEquals("6000000.00", app.budgets().progress(YearMonth.now()).get(0).budget().getLimit()
                .toPlainString());
        click("previousMonth");
        click("monthLabel");
        click("New budget");
        selectByText("Applies to", "Shopping");
        type("Limit", "100.000");
        press("save");
        clickNth("Delete", 2); // keseluruhan, Food, Shopping
        answer("confirm");
        assertEquals(2, app.budgets().progress(YearMonth.now()).size());
    }

    private void savings() throws Exception {
        nav("Savings Goals");
        click("New goal");
        type("Goal name", "New laptop");
        type("Target amount", "12.000.000");
        type("Current amount", "1.000.000");
        press("save");
        assertEquals(1, app.savings().findAll().size());
        click("Add contribution");
        type("Amount", "99.000.000");
        press("save");
        assertTrue(!dialogText().isBlank());
        type("Amount", "500.000");
        press("save");
        assertEquals("1500000.00", app.savings().totalSaved().toPlainString());
        click("Edit");
        type("Description", "For university work");
        press("save");
        click("New goal");
        type("Goal name", "Temporary");
        type("Target amount", "10.000");
        press("save");
        assertEquals(2, app.savings().findAll().size());
        // Tenggat sama dan id lebih besar, sehingga target sementara menjadi kartu kedua.
        clickNth("Delete", 1);
        answer("confirm");
        assertEquals(1, app.savings().findAll().size());
    }

    private void categories() throws Exception {
        nav("Categories");
        click("New category");
        type("Name", "Pets");
        click("colour:#EF4444");
        click("icon:pet");
        press("save");
        assertEquals(16, app.categories().findAll().size());
        click("edit:Pets");
        type("Name", "Animals");
        press("save");
        click("delete:Animals");
        answer("confirm");
        assertEquals(15, app.categories().findAll().size());
        click("delete:Food"); // masih dipakai: harus dipindahkan
        click("Cancel");
        assertEquals(15, app.categories().findAll().size());
    }

    private void settings() throws Exception {
        nav("Settings");
        type("profileName", "Demo Student");
        edt(() -> {
            ((JSpinner) find("threshold")).setValue(75);
            ((JCheckBox) find("confirmOverBudget")).setSelected(true);
        });
        click("Save preferences");
        assertEquals("Demo Student", app.settings().user().getName());
        assertEquals(75, app.settings().user().getWarningThreshold());
        edt(() -> combo("currency").setSelectedItem(model.Money.Currency.USD));
        click("Save preferences");
        assertEquals(model.Money.Currency.USD, app.settings().user().getCurrency());
        edt(() -> combo("currency").setSelectedItem(model.Money.Currency.IDR));
        click("Save preferences");

        click("Add method");
        type("Name", "Voucher");
        press("save");
        click("rename:Voucher");
        type("Name", "Gift card");
        press("save");
        click("delete:Gift card");
        answer("confirm");
        click("delete:Cash");
        answer("confirm");
        answer("OK"); // masih dipakai
        assertEquals(5, app.settings().paymentMethods().size());

        click("Change password");
        type("Current password", "wrong-password");
        type("New password", TEST_PASSWORD);
        type("Confirm password", TEST_PASSWORD);
        press("save");
        assertTrue(dialogText().contains("Wrong password"), dialogText());
        type("Current password", TEST_PASSWORD);
        press("save");

        click("themeToggle");
        assertTrue(app.settings().user().isDarkMode());
        click("themeToggle");
        click("theme:Dark");
        click("Save preferences");
        assertTrue(Theme.isDark());
        click("theme:Light");
        click("Save preferences");
        click("account");
        click("avatar");
    }

    /** Contoh data khusus untuk tangkapan layar; disimpan di database sementara. */
    private void seedHistory() {
        for (int back = 5; back >= 0; back--) {
            LocalDate day = YearMonth.now().minusMonths(back).atDay(3);
            if (back > 0) {
                add(Income.TYPE, "Monthly salary", "8.500.000", "Salary", day);
                add(Expense.TYPE, "Groceries", (800 + back * 90) + "000", "Food", day.plusDays(2));
                add(Expense.TYPE, "Electricity and water", "620.000", "Bills", day.plusDays(5));
            }
            add(Income.TYPE, "Design project", (900 + back * 150) + "000", "Freelance", day.plusDays(8));
            add(Expense.TYPE, "Train pass", "300.000", "Transportation", day.plusDays(4));
            add(Expense.TYPE, "Course books", (200 + back * 60) + "000", "Education", day.plusDays(10));
            add(Expense.TYPE, "Streaming", "159.000", "Subscription", day.plusDays(12));
        }
    }

    private void add(String type, String title, String amount, String categoryName, LocalDate date) {
        Category category = app.categories().findAll().stream()
                .filter(c -> c.getName().equals(categoryName)).findFirst().orElseThrow();
        app.transactions().save(app.transactions().build(0, new TransactionService.Form(type, title, amount,
                category, date.toString(), app.settings().paymentMethods().get(1), "")), true);
    }

    private void dashboard() throws Exception {
        nav("Dashboard");
        click("previousMonth");
        click("nextMonth");
        click("monthLabel");
        selectByText("period", "All time");
        selectByText("period", "Custom range");
        enter("dashboardFrom", "nope");
        answer("OK");
        pickDay("dashboardFrom", LocalDate.now().withDayOfMonth(1));
        enter("dashboardFrom", LocalDate.now().minusMonths(2).toString());
        selectByText("period", "Selected month");
        edt(() -> combo("range").setSelectedItem(12));
        edt(() -> combo("range").setSelectedItem(6));

        int before = app.transactions().findAll().size();
        click("Add expense");
        type("Title", "Coffee");
        type("Amount", "35.000");
        selectByText("Category", "Food");
        press("save");
        if (!dialogs().isEmpty()) {
            answer("confirm");
        }
        assertEquals(before + 1, app.transactions().findAll().size());
        for (String button : new String[]{"Add income", "Create budget", "Add savings goal"}) {
            nav("Dashboard");
            click(button);
            click("Cancel");
        }
        for (String button : new String[]{"View all", "Manage budgets", "Open reports"}) {
            nav("Dashboard");
            click(button);
        }
    }

    /** Kontrol di header dan sidebar. */
    private void chrome() throws Exception {
        nav("Dashboard");
        click("Notifications");
        assertTrue(MenuSelectionManager.defaultManager().getSelectedPath().length > 0, "no notification menu");
        edt(() -> MenuSelectionManager.defaultManager().clearSelectedPath());
        click("logout");
        answer("Cancel");
        click("logout");
        answer("confirm");
        shot("00-landing-returning");
        // Akun kedua mulai dalam keadaan kosong dan tidak melihat catatan akun pertama.
        click("landingSignUp");
        type("authName", "Second Person");
        type("authPassword", TEST_PASSWORD);
        type("authConfirm", TEST_PASSWORD);
        click("submit");
        nav("Transactions");
        assertTrue(first(frame, JLabel.class, l -> "No transactions yet".equals(l.getText())).isShowing());
        click("logout");
        answer("confirm");
        click("landingLogin");
        type("authName", "Demo Student");
        type("authPassword", "not-the-password");
        click("submit");
        assertTrue(find("authPassword").isShowing());
        shot("00-login");
        type("authPassword", TEST_PASSWORD);
        click("submit");
        assertTrue(find("nav:Dashboard").isShowing());
    }

    private void reports() throws Exception {
        nav("Financial Reports");
        edt(() -> combo("reportMonth").setSelectedItem(YearMonth.now().minusMonths(1).getMonth()));
        edt(() -> combo("reportYear").setSelectedItem(YearMonth.now().minusMonths(1).getYear()));
        edt(() -> combo("reportMonth").setSelectedItem(YearMonth.now().getMonth()));
        edt(() -> combo("reportYear").setSelectedItem(YearMonth.now().getYear()));
        File target = directory.resolve("export-test").toFile();
        edt(() -> frame.setSavePicker(suggested -> target));
        click("Export CSV");
        Path csv = directory.resolve("export-test.csv");
        for (int i = 0; i < 50 && !Files.exists(csv); i++) {
            Thread.sleep(100);
        }
        Thread.sleep(300);
        assertTrue(Files.readString(csv).contains("Finora monthly report"));
    }

    private void screenshots() throws Exception {
        edt(() -> frame.setSize(1440, 900));
        String[][] screens = {{"Dashboard", "01-dashboard"}, {"Transactions", "02-transactions"},
            {"Budgets", "03-budgets"}, {"Savings Goals", "04-savings"}, {"Financial Reports", "05-reports"},
            {"Categories", "06-categories"}, {"Settings", "07-settings"}};
        for (String[] screen : screens) {
            nav(screen[0]);
            shot(screen[1]);
        }
        edt(() -> frame.setSize(1440, 1500));
        nav("Dashboard");
        shot("08-dashboard-full");
        nav("Financial Reports");
        shot("09-reports-full");
        click("themeToggle");
        nav("Dashboard");
        shot("10-dashboard-dark");
        edt(() -> frame.setSize(1440, 900));
        nav("Transactions");
        shot("11-transactions-dark");
        edt(() -> frame.setSize(1100, 680));
        nav("Dashboard");
        shot("12-minimum-size");
    }

    // ---- pengendali ----

    private static void keepWindowsOutOfTheWay() {
        Toolkit.getDefaultToolkit().addAWTEventListener(event -> {
            if (event instanceof HierarchyEvent h && h.getComponent() instanceof Window window) {
                window.setAutoRequestFocus(false);
                if (!window.isVisible()) {
                    window.setFocusableWindowState(false);
                }
                if (window.getX() > -10000) {
                    window.setLocation(-20000, 100);
                }
            }
        }, AWTEvent.HIERARCHY_EVENT_MASK);
    }

    private static void edt(Runnable action) throws Exception {
        SwingUtilities.invokeAndWait(action);
        settle();
    }

    private static void settle() throws Exception {
        Thread.sleep(80);
        SwingUtilities.invokeAndWait(() -> {
        });
    }

    private static List<JDialog> dialogs() {
        List<JDialog> open = new ArrayList<>();
        for (Window w : Window.getWindows()) {
            if (w instanceof JDialog d && d.isShowing()) {
                open.add(0, d); // terbaru lebih dahulu
            }
        }
        return open;
    }

    private Container scope() {
        return dialogs().isEmpty() ? frame : dialogs().get(0);
    }

    private static <T> void collect(Component root, Class<T> type, Predicate<T> test, List<T> found) {
        if (type.isInstance(root) && root.isShowing() && test.test(type.cast(root))) {
            found.add(type.cast(root));
        }
        if (root instanceof Container container) {
            for (Component child : container.getComponents()) {
                collect(child, type, test, found);
            }
        }
    }

    private static <T> T first(Component root, Class<T> type, Predicate<T> test) {
        List<T> found = new ArrayList<>();
        collect(root, type, test, found);
        if (found.isEmpty()) {
            throw new AssertionError("No matching " + type.getSimpleName() + " on screen");
        }
        return found.get(0);
    }

    private Component find(String name) {
        try {
            return first(scope(), JComponent.class, c -> name.equals(c.getName()));
        } catch (AssertionError e) {
            throw new AssertionError("Component not found: " + name);
        }
    }

    private void nav(String screen) throws Exception {
        click("nav:" + screen, "nav:" + screen);
    }

    private void click(String name) throws Exception {
        click(name, name);
    }

    /** Mengeklik tanpa memblokir, agar dialog modal dapat dikendalikan setelahnya. */
    private void click(String label, String name) throws Exception {
        AbstractButton button = (AbstractButton) find(name);
        assertTrue(button.isEnabled(), label + " is disabled");
        SwingUtilities.invokeLater(button::doClick);
        settle();
    }

    private void clickNth(String name, int index) throws Exception {
        List<AbstractButton> found = new ArrayList<>();
        collect(scope(), AbstractButton.class, b -> name.equals(b.getName()), found);
        SwingUtilities.invokeLater(found.get(index)::doClick);
        settle();
    }

    private void press(String name) throws Exception {
        click(name, name);
    }

    private void answer(String text) throws Exception {
        assertTrue(!dialogs().isEmpty(), "Expected a dialog to answer with " + text);
        List<AbstractButton> all = new ArrayList<>();
        collect(dialogs().get(0), AbstractButton.class, b -> true, all);
        AbstractButton button = all.stream().filter(b -> text.equals(b.getName()) || text.equals(b.getText())).findFirst().orElseThrow(
                () -> new AssertionError("No button " + text + " in " + dialogs().get(0).getTitle() + " "
                        + dialogs().size() + ": " + all.stream().map(AbstractButton::getText).toList()));
        SwingUtilities.invokeLater(button::doClick);
        settle();
    }

    private String dialogText() {
        StringBuilder text = new StringBuilder();
        if (dialogs().isEmpty()) {
            return "";
        }
        List<JLabel> labels = new ArrayList<>();
        collect(dialogs().get(0), JLabel.class, l -> l.getText() != null && l.getText().startsWith("<html>"), labels);
        labels.forEach(l -> text.append(l.getText()));
        return text.toString();
    }

    private void type(String name, String value) throws Exception {
        JTextField field = (JTextField) find(name);
        edt(() -> field.setText(value));
    }

    private JComboBox<?> combo(String name) {
        return (JComboBox<?>) find(name);
    }

    private void select(String name, Object value) throws Exception {
        JComboBox<?> box = combo(name);
        edt(() -> box.setSelectedItem(value));
    }

    private void selectByText(String name, String text) throws Exception {
        JComboBox<?> box = combo(name);
        edt(() -> selectItemByText(box, text));
    }

    private static void selectItemByText(JComboBox<?> box, String text) {
        for (int i = 0; i < box.getItemCount(); i++) {
            if (String.valueOf(box.getItemAt(i)).equals(text)) {
                box.setSelectedIndex(i);
                return;
            }
        }
        throw new AssertionError("No item " + text);
    }

    private JTable table() {
        return (JTable) find("transactionTable");
    }

    private int rowOf(JTable table, String title) {
        for (int row = 0; row < table.getRowCount(); row++) {
            if (title.equals(table.getValueAt(row, 0))) {
                return row;
            }
        }
        throw new AssertionError("No row " + title);
    }

    /** Memilih satu baris lalu menjalankan aksi keyboardnya (Enter atau Delete). */
    private void rowAction(String title, String action) throws Exception {
        JTable table = table();
        edt(() -> table.setRowSelectionInterval(rowOf(table, title), rowOf(table, title)));
        SwingUtilities.invokeLater(() -> table.getActionMap().get(action)
                .actionPerformed(new java.awt.event.ActionEvent(table, 0, action)));
        settle();
    }

    private void enter(String name, String value) throws Exception {
        JTextField field = (JTextField) find(name);
        SwingUtilities.invokeLater(() -> {
            field.setText(value);
            field.postActionEvent();
        });
        settle();
    }

    /** Membuka kalender pada kolom tanggal lalu mengeklik satu hari. */
    private void pickDay(String name, LocalDate day) throws Exception {
        JTextField field = (JTextField) find(name);
        edt(() -> ((AbstractButton) field.getClientProperty("JTextField.trailingComponent")).doClick());
        Component popup = MenuSelectionManager.defaultManager().getSelectedPath()[0].getComponent();
        edt(() -> {
            JComponent root = (JComponent) popup;
            BufferedImage image = new BufferedImage(root.getWidth() * 2, root.getHeight() * 2,
                    BufferedImage.TYPE_INT_RGB);
            var g = image.createGraphics();
            g.scale(2, 2);
            root.paint(g);
            g.dispose();
            try {
                ImageIO.write(image, "png", new File("target/calendar.png"));
            } catch (java.io.IOException e) {
                throw new AssertionError(e);
            }
        });
        AbstractButton button = first(popup, AbstractButton.class, b -> ("day:" + day).equals(b.getName()));
        edt(button::doClick);
        assertEquals(day.toString(), field.getText());
    }

    private void clickTrash(String title) throws Exception {
        JTable table = table();
        SwingUtilities.invokeLater(() -> {
            java.awt.Rectangle cell = table.getCellRect(rowOf(table, title), 5, true);
            table.dispatchEvent(new java.awt.event.MouseEvent(table, java.awt.event.MouseEvent.MOUSE_CLICKED,
                    System.currentTimeMillis(), 0, cell.x + cell.width - 20, cell.y + cell.height / 2, 1, false,
                    java.awt.event.MouseEvent.BUTTON1));
        });
        settle();
    }

    private void selectListItem(String name, String text) throws Exception {
        JList<?> list = (JList<?>) find(name);
        edt(() -> {
            for (int i = 0; i < list.getModel().getSize(); i++) {
                if (String.valueOf(list.getModel().getElementAt(i)).equals(text)) {
                    list.setSelectedIndex(i);
                    return;
                }
            }
            throw new AssertionError("No list item " + text);
        });
    }

    private void shot(String name) throws Exception {
        Thread.sleep(400);
        edt(() -> {
            frame.validate();
            // Toast hanya sementara; tidak dimasukkan ke gambar dokumentasi.
            for (Component c : frame.getLayeredPane().getComponentsInLayer(javax.swing.JLayeredPane.POPUP_LAYER)) {
                frame.getLayeredPane().remove(c);
            }
        });
        edt(() -> {
            JComponent root = frame.getRootPane();
            // Merender pada skala layar agar teks diukur dan digambar dengan cara yang sama.
            double scale = frame.getGraphicsConfiguration().getDefaultTransform().getScaleX();
            System.out.println("display scale " + scale);
            BufferedImage image = new BufferedImage((int) (root.getWidth() * scale),
                    (int) (root.getHeight() * scale), BufferedImage.TYPE_INT_RGB);
            var g = image.createGraphics();
            g.scale(scale, scale);
            root.paint(g);
            g.dispose();
            try {
                File folder = new File("docs/screenshots");
                folder.mkdirs();
                ImageIO.write(image, "png", new File(folder, name + ".png"));
            } catch (java.io.IOException e) {
                throw new AssertionError(e);
            }
        });
    }
}
