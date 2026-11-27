package view;

import java.awt.Dimension;
import javax.swing.JButton;

/** Round icon-only button with a tooltip and accessible name. */
class IconButton extends JButton {
    IconButton(String icon, String label, Runnable action) {
        this(icon, label, 36, action);
    }

    IconButton(String icon, String label, int size, Runnable action) {
        setName(label);
        setIcon(Icons.line(icon, Theme.text(), size >= 36 ? 18 : 14));
        setToolTipText(label);
        getAccessibleContext().setAccessibleName(label);
        Dimension d = new Dimension(size, size);
        setPreferredSize(d);
        setMinimumSize(d);
        setMaximumSize(d);
        putClientProperty("JButton.buttonType", "roundRect");
        putClientProperty("FlatLaf.style", "margin: 0,0,0,0; focusWidth: 1");
        addActionListener(e -> Ui.run(this, action));
    }
}
