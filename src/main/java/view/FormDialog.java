package view;

import exception.FinoraException;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.KeyEvent;
import java.util.function.BooleanSupplier;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/**
 * Modal form. The save callback returns true to close; a FinoraException is shown
 * inside the dialog so the user can correct the input without losing it.
 */
class FormDialog extends JDialog {
    private final JPanel fields = new JPanel(new GridBagLayout());
    private final JLabel message = Ui.label(" ", 12f, 0, Theme.expense());
    private int rows;

    FormDialog(Component parent, String title) {
        super(SwingUtilities.getWindowAncestor(parent), title, Dialog.ModalityType.APPLICATION_MODAL);
        setName("formDialog");
        fields.setBorder(BorderFactory.createEmptyBorder(16, 20, 8, 20));
    }

    void field(String label, JComponent input) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = rows;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(5, 0, 5, 12);
        JLabel text = new JLabel(label);
        text.setLabelFor(input);
        fields.add(text, c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(5, 0, 5, 0);
        input.setName(label);
        fields.add(input, c);
        rows++;
    }

    void open(String saveText, BooleanSupplier onSave) {
        JButton save = Ui.primary(saveText, () -> {
        });
        save.setName("save");
        save.addActionListener(e -> {
            message.setText(" ");
            try {
                if (onSave.getAsBoolean()) {
                    dispose();
                }
            } catch (FinoraException ex) {
                showError(ex.getMessage());
            } catch (RuntimeException ex) {
                ex.printStackTrace();
                showError("Unexpected error: " + ex.getMessage());
            }
        });
        JButton cancel = Ui.button("Cancel", this::dispose);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(cancel);
        actions.add(save);
        message.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 20));
        JPanel south = new JPanel(new BorderLayout());
        south.add(message, BorderLayout.NORTH);
        south.add(actions, BorderLayout.SOUTH);
        south.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 12));

        add(fields, BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(save);
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
        setMinimumSize(new Dimension(440, getHeight()));
        setSize(Math.max(440, getWidth()), getHeight());
        setLocationRelativeTo(getOwner());
        setVisible(true);
    }

    private void showError(String text) {
        // HTML wraps long messages; the text is escaped first.
        String safe = text.replace("&", "&amp;").replace("<", "&lt;");
        message.putClientProperty("html.disable", null);
        message.setText("<html><body style='width:300px'>" + safe + "</body></html>");
        pack();
    }
}
