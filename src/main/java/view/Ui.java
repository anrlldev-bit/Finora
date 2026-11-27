package view;

import exception.FinoraException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Small factories for text and simple containers, and safe action handling. */
final class Ui {

    private Ui() {
    }

    static JLabel label(String text, float size, int style, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(style, size));
        label.setForeground(color);
        // User text must never be rendered as HTML.
        label.putClientProperty("html.disable", Boolean.TRUE);
        return label;
    }

    static JLabel heading(String text) {
        return label(text, Theme.HEADING, Font.BOLD, Theme.text());
    }

    static JLabel body(String text) {
        return label(text, Theme.BODY, Font.PLAIN, Theme.text());
    }

    static JLabel muted(String text) {
        return label(text, Theme.CAPTION, Font.PLAIN, Theme.muted());
    }

    static JLabel value(String text) {
        JLabel value = label(text, Theme.VALUE, Font.BOLD, Theme.text());
        value.setToolTipText(text);
        return value;
    }

    /** Secondary (outlined) button. */
    static JButton button(String text, Runnable action) {
        JButton button = new JButton(text);
        button.setName(text);
        button.putClientProperty("FlatLaf.style", "margin: 7,16,7,16; focusWidth: 1");
        button.addActionListener(e -> run(button, action));
        return button;
    }

    /** Runs a user action; every failure becomes a readable dialog instead of a crash. */
    static boolean run(Component parent, Runnable action) {
        try {
            action.run();
            return true;
        } catch (FinoraException e) {
            ModalDialog.message(parent, "Finora", e.getMessage());
        } catch (RuntimeException e) {
            e.printStackTrace();
            ModalDialog.message(parent, "Finora", "Unexpected error: " + e.getMessage());
        }
        return false;
    }

    static JPanel column(JComponent... parts) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        for (JComponent part : parts) {
            add(panel, part, panel.getComponentCount() == 0 ? 0 : Theme.XS);
        }
        return panel;
    }

    /** Adds to a column with a gap above, keeping everything left aligned. */
    static void add(JPanel column, JComponent part, int gap) {
        if (gap > 0) {
            column.add(Box.createVerticalStrut(gap));
        }
        part.setAlignmentX(Component.LEFT_ALIGNMENT);
        column.add(part);
    }

    /** Keeps content at its natural height when its container is taller. */
    static JPanel top(JComponent content) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        panel.add(content, BorderLayout.NORTH);
        return panel;
    }

    static JPanel row(Component center, Component east) {
        JPanel panel = new JPanel(new BorderLayout(Theme.MD, 0));
        panel.setOpaque(false);
        panel.add(center, BorderLayout.CENTER);
        panel.add(east, BorderLayout.EAST);
        return panel;
    }

    static JPanel inline(Component... parts) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        panel.setOpaque(false);
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                panel.add(Box.createHorizontalStrut(Theme.SM));
            }
            panel.add(parts[i]);
        }
        return panel;
    }
}
