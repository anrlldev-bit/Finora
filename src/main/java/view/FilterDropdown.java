package view;

import java.awt.Component;
import java.util.function.Function;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JList;

/** Pill drop-down; the label function decides how each item reads. */
class FilterDropdown<T> extends JComboBox<T> {
    FilterDropdown(String name, Function<T, String> label) {
        setName(name);
        getAccessibleContext().setAccessibleName(name);
        putClientProperty("FlatLaf.style", "arc: 999; padding: 6,12,6,6");
        setRenderer(new DefaultListCellRenderer() {
            @Override
            @SuppressWarnings("unchecked")
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focus) {
                putClientProperty("html.disable", Boolean.TRUE);
                return super.getListCellRendererComponent(list, label.apply((T) value), index, selected, focus);
            }
        });
    }
}
