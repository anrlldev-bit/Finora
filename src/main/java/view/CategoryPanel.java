package view;

import app.AppContext;
import java.awt.Color;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import model.Category;
import model.Transaction.TransactionFactory;
import view.MainFrame.BasePanel;
import view.ModalDialog.ToastNotification;
import view.ModalDialog.TransactionDialog;
import view.Theme.CategoryIcons;
import view.Theme.Icons;
import view.Ui.FilterDropdown;
import view.Ui.IconButton;
import view.Ui.Layouts;
import view.Ui.PrimaryButton;

/** Layar pengelolaan kategori pemasukan dan pengeluaran. */
class CategoryPanel extends BasePanel {
    private static final String[] COLOURS = {"#10B981", "#14B8A6", "#0EA5E9", "#3B82F6", "#6366F1",
            "#8B5CF6", "#EC4899", "#EF4444", "#F97316", "#F59E0B", "#84CC16", "#64748B"};

    private final JPanel body = holder();

    private final javax.swing.JComponent actions;

    CategoryPanel(AppContext app, MainFrame frame) {
        super(app, frame);
        actions = Ui.inline(new PrimaryButton("New category", () -> dialog(null)));
        page.block(body);
    }

    @Override
    javax.swing.JComponent headerActions() {
        return actions;
    }

    @Override
    String subtitle() {
        return "Group your transactions.";
    }

    @Override
    void refresh() {
        List<Card> columns = new ArrayList<>();
        for (String type : TransactionFactory.types()) {
            JPanel list = Ui.column();
            for (Category category : app.categories().findByType(type)) {
                int used = app.categories().usage(category);
                JLabel name = Ui.body(category.getName());
                name.setIcon(CategoryIcons.tile(category, 36));
                name.setIconTextGap(Theme.MD);
                IconButton edit = new IconButton("edit", "Edit " + category.getName(), 32,
                        () -> dialog(category));
                edit.setName("edit:" + category.getName());
                IconButton delete = new IconButton("trash", "Delete " + category.getName(), 32,
                        () -> delete(category));
                delete.setName("delete:" + category.getName());
                JPanel row = Ui.row(name, Ui.inline(Ui.muted(used + " used"), edit, delete));
                row.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(list.getComponentCount() == 0 ? 0 : 1, 0, 0, 0,
                                Theme.border()),
                        BorderFactory.createEmptyBorder(8, 0, 8, 0)));
                Ui.add(list, row, 0);
            }
            columns.add(Card.titled(TransactionDialog.typeLabel(type) + " categories", null, null, Ui.top(list)));
        }
        replace(body, Layouts.grid(380, 2, columns));
    }

    /** Dialog tambah atau ubah kategori: nama, ikon, dan warna. */
    private void dialog(Category existing) {
        ModalDialog dialog = new ModalDialog(this, existing == null ? "New category" : "Edit category");
        JTextField name = new JTextField(existing == null ? "" : existing.getName(), 20);
        FilterDropdown<String> type = new FilterDropdown<>("Type", TransactionDialog::typeLabel);
        TransactionFactory.types().forEach(type::addItem);
        String[] icon = {existing != null && CategoryIcons.KEYS.contains(existing.getIcon())
                ? existing.getIcon() : "other"};
        JPanel icons = new JPanel(new java.awt.GridLayout(0, 7, 4, 4));
        icons.setOpaque(false);
        ButtonGroup iconGroup = new ButtonGroup();
        for (String key : CategoryIcons.KEYS) {
            JToggleButton choice = new JToggleButton(CategoryIcons.tile(key, new Color(0x64748B), 32));
            choice.setName("icon:" + key);
            choice.setToolTipText(key);
            choice.getAccessibleContext().setAccessibleName("Icon " + key);
            choice.putClientProperty("JButton.buttonType", "borderless");
            choice.putClientProperty("FlatLaf.style", "margin: 3,3,3,3; arc: 14; selectedBackground: #C6FF00");
            choice.setSelected(key.equals(icon[0]));
            choice.addActionListener(e -> icon[0] = key);
            iconGroup.add(choice);
            icons.add(choice);
        }
        String[] colour = {existing == null ? COLOURS[0] : existing.getColor()};
        JPanel swatches = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        swatches.setOpaque(false);
        ButtonGroup group = new ButtonGroup();
        for (String hex : COLOURS) {
            JToggleButton swatch = new JToggleButton();
            swatch.setName("colour:" + hex);
            swatch.setIcon(Icons.text("", Color.decode(hex), Color.WHITE, 16));
            swatch.setSelectedIcon(Icons.text("✓", Color.decode(hex), Color.WHITE, 16));
            swatch.getAccessibleContext().setAccessibleName("Colour " + hex);
            swatch.putClientProperty("JButton.buttonType", "borderless");
            swatch.putClientProperty("FlatLaf.style", "margin: 3,2,3,2");
            swatch.setSelected(hex.equalsIgnoreCase(colour[0]));
            swatch.addActionListener(e -> colour[0] = hex);
            group.add(swatch);
            swatches.add(swatch);
        }
        if (existing != null) {
            type.setSelectedItem(existing.getType());
        }
        dialog.field("Name", name);
        dialog.field("Type", type);
        dialog.field("Icon", icons);
        dialog.field("Colour", swatches);
        dialog.open("Save", () -> {
            app.categories().save(existing == null ? 0 : existing.getId(), name.getText(),
                    (String) type.getSelectedItem(), icon[0], colour[0]);
            refresh();
            ToastNotification.success(this, "Category saved");
            return true;
        });
    }

    /** Menghapus kategori; meminta pengganti jika masih dipakai. */
    private void delete(Category category) {
        int used = app.categories().usage(category);
        if (used == 0) {
            if (ModalDialog.confirm(this, "Delete category", "Delete \"" + category.getName()
                    + "\"?\nBudgets set for this category are removed too.", "Delete")) {
                app.categories().delete(category, null);
                refresh();
                ToastNotification.success(this, "Category deleted");
            }
            return;
        }
        ModalDialog dialog = new ModalDialog(this, "Reassign transactions");
        dialog.note("\"" + category.getName() + "\" is used by " + used
                + " transaction(s). Choose where to move them.");
        FilterDropdown<Category> replacement = new FilterDropdown<>("Move to", c -> c == null ? "" : c.getName());
        app.categories().findByType(category.getType()).stream().filter(c -> !c.equals(category))
                .forEach(replacement::addItem);
        dialog.field("Move to", replacement);
        dialog.open("Move and delete", () -> {
            app.categories().delete(category, (Category) replacement.getSelectedItem());
            refresh();
            ToastNotification.success(this, "Category deleted");
            return true;
        });
    }
}
