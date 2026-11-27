package view;

import exception.FinoraException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GraphicsDevice;
import java.awt.Point;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.BooleanSupplier;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.KeyStroke;
import javax.swing.RootPaneContainer;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Rounded modal that fades in over a dimmed window. For forms, the save callback
 * returns true to close; a FinoraException is shown inline so input is not lost.
 */
class ModalDialog extends JDialog {
    private static final int WIDTH = 440;

    private final JPanel fields = Ui.column();
    private final JLabel error = Ui.label(" ", Theme.CAPTION, Font.PLAIN, Theme.expense());
    private final JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, Theme.SM, 0));
    private final boolean translucent;

    ModalDialog(Component parent, String title) {
        super(parent == null ? null : parent instanceof Window w ? w : SwingUtilities.getWindowAncestor(parent),
                title, Dialog.ModalityType.APPLICATION_MODAL);
        setName("modal");
        setUndecorated(true);
        GraphicsDevice device = getGraphicsConfiguration().getDevice();
        translucent = device.isWindowTranslucencySupported(GraphicsDevice.WindowTranslucency.TRANSLUCENT);

        JPanel root = new JPanel(new BorderLayout(0, Theme.LG));
        root.setBackground(Theme.surface());
        root.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.border()),
                BorderFactory.createEmptyBorder(Theme.XL, Theme.XL, Theme.LG, Theme.XL)));
        JLabel heading = Ui.label(title, 18f, Font.BOLD, Theme.text());
        root.add(Ui.row(heading, new IconButtonClose(this::dispose)), BorderLayout.NORTH);
        root.add(fields, BorderLayout.CENTER);
        actions.setOpaque(false);
        JPanel south = Ui.column();
        error.setVisible(false);
        Ui.add(south, error, 0);
        Ui.add(south, actions, Theme.SM);
        root.add(south, BorderLayout.SOUTH);
        setContentPane(root);
        getRootPane().setWindowDecorationStyle(JRootPane.NONE);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        draggable(heading);
    }

    private static final class IconButtonClose extends JButton {
        IconButtonClose(Runnable close) {
            super("✕");
            setName("close");
            getAccessibleContext().setAccessibleName("Close");
            setToolTipText("Close");
            putClientProperty("JButton.buttonType", "borderless");
            addActionListener(e -> close.run());
        }
    }

    private void draggable(Component handle) {
        MouseAdapter drag = new MouseAdapter() {
            private Point from;

            @Override
            public void mousePressed(MouseEvent e) {
                from = e.getPoint();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                setLocation(getX() + e.getX() - from.x, getY() + e.getY() - from.y);
            }
        };
        handle.addMouseListener(drag);
        handle.addMouseMotionListener(drag);
    }

    void field(String label, JComponent input) {
        JLabel caption = Ui.muted(label);
        caption.setLabelFor(input);
        input.setName(label);
        input.getAccessibleContext().setAccessibleName(label);
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE, input.getPreferredSize().height + 8));
        Ui.add(fields, caption, fields.getComponentCount() == 0 ? 0 : Theme.MD);
        Ui.add(fields, input, Theme.XS);
    }

    void note(String text) {
        JLabel note = Ui.body(text);
        // HTML wraps long messages; the text is escaped first.
        note.putClientProperty("html.disable", null);
        note.setText("<html><body style='width:280px'>" + escape(text) + "</body></html>");
        Ui.add(fields, note, fields.getComponentCount() == 0 ? 0 : Theme.MD);
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace("\n", "<br>");
    }

    /** Shows a form with Cancel and a primary save button. */
    void open(String saveText, BooleanSupplier onSave) {
        JButton save = new PrimaryButton(saveText, () -> {
        });
        save.setName("save");
        save.addActionListener(e -> {
            error.setVisible(false);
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
        actions.add(Ui.button("Cancel", this::dispose));
        actions.add(save);
        getRootPane().setDefaultButton(save);
        present();
    }

    private void showError(String text) {
        error.putClientProperty("html.disable", null);
        error.setText("<html><body style='width:280px'>" + escape(text) + "</body></html>");
        error.setVisible(true);
        pack();
        setSize(Math.max(WIDTH, getWidth()), getHeight());
    }

    private void present() {
        pack();
        setSize(Math.max(WIDTH, getWidth()), getHeight());
        setLocationRelativeTo(getOwner());
        Component previousGlass = dim();
        if (translucent) {
            setShape(new java.awt.geom.RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 28, 28));
            setOpacity(0f);
            Timer fade = new Timer(15, null);
            fade.addActionListener(e -> {
                float next = Math.min(1f, getOpacity() + 0.12f);
                setOpacity(next);
                if (next >= 1f) {
                    fade.stop();
                }
            });
            fade.start();
        }
        setVisible(true);
        // setVisible blocks until the dialog closes; then the dimming is removed.
        if (previousGlass != null) {
            RootPaneContainer owner = (RootPaneContainer) getOwner();
            owner.getGlassPane().setVisible(false);
            owner.getRootPane().setGlassPane(previousGlass);
        }
    }

    /** Darkens the owner window and returns its previous glass pane. */
    private Component dim() {
        if (!(getOwner() instanceof RootPaneContainer owner) || getOwner() instanceof ModalDialog) {
            return null;
        }
        Component previous = owner.getGlassPane();
        JPanel shade = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(new Color(0, 0, 0, 110));
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        shade.setOpaque(false);
        owner.getRootPane().setGlassPane(shade);
        shade.setVisible(true);
        return previous;
    }

    @Override
    public void setSize(int width, int height) {
        super.setSize(width, height);
        if (translucent && isUndecorated()) {
            setShape(new java.awt.geom.RoundRectangle2D.Float(0, 0, width, height, 28, 28));
        }
    }

    static void message(Component parent, String title, String text) {
        ModalDialog dialog = new ModalDialog(parent, title);
        dialog.note(text);
        JButton ok = new PrimaryButton("OK", dialog::dispose);
        dialog.actions.add(ok);
        dialog.getRootPane().setDefaultButton(ok);
        dialog.present();
    }

    static boolean confirm(Component parent, String title, String text, String yes) {
        ModalDialog dialog = new ModalDialog(parent, title);
        dialog.note(text);
        boolean[] answer = {false};
        JButton accept = new PrimaryButton(yes, () -> {
            answer[0] = true;
            dialog.dispose();
        });
        accept.setName("confirm");
        dialog.actions.add(Ui.button("Cancel", dialog::dispose));
        dialog.actions.add(accept);
        dialog.present();
        return answer[0];
    }
}
