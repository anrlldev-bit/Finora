package view;

import java.awt.Component;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JList;

/** Shows type codes such as INCOME as "Income"; null means every type. */
class TypeRenderer extends DefaultListCellRenderer {

    static String label(String code) {
        return code.charAt(0) + code.substring(1).toLowerCase(java.util.Locale.ROOT);
    }

    @Override
    public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                  boolean selected, boolean focus) {
        return super.getListCellRendererComponent(list,
                value == null ? "All types" : label((String) value), index, selected, focus);
    }
}
