package view;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.RootPaneContainer;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/** Short slide-in message at the bottom right of the window. */
class ToastNotification extends JLabel {

    private ToastNotification(String message, Color dot) {
        super(message);
        setName("toast");
        putClientProperty("html.disable", Boolean.TRUE);
        setIcon(Icons.text("•", dot, Theme.INK, 14));
        setIconTextGap(Theme.SM);
        setForeground(Color.WHITE);
        setFont(Theme.font(java.awt.Font.PLAIN, Theme.BODY));
        setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 20));
    }

    static void success(Component source, String message) {
        show(source, message, Theme.LIME);
    }

    static void warning(Component source, String message) {
        show(source, message, Theme.WARNING_FILL);
    }

    static void error(Component source, String message) {
        show(source, message, Theme.EXPENSE_FILL);
    }

    private static void show(Component source, String message, Color dot) {
        Component root = source instanceof RootPaneContainer ? source : SwingUtilities.getWindowAncestor(source);
        if (!(root instanceof RootPaneContainer container)) {
            return;
        }
        JLayeredPane layers = container.getLayeredPane();
        for (Component old : layers.getComponentsInLayer(JLayeredPane.POPUP_LAYER)) {
            if (old instanceof ToastNotification) {
                layers.remove(old);
            }
        }
        ToastNotification toast = new ToastNotification(message, dot);
        Dimension size = toast.getPreferredSize();
        int width = Math.min(size.width, layers.getWidth() - 48);
        int x = layers.getWidth() - width - 24;
        int target = layers.getHeight() - size.height - 24;
        toast.setBounds(x, target + 24, width, size.height);
        layers.add(toast, JLayeredPane.POPUP_LAYER);
        Timer slide = new Timer(15, null);
        slide.addActionListener(e -> {
            int y = Math.max(target, toast.getY() - 4);
            toast.setLocation(x, y);
            if (y == target) {
                slide.stop();
            }
        });
        slide.start();
        Timer hide = new Timer(3500, e -> {
            layers.remove(toast);
            layers.repaint();
        });
        hide.setRepeats(false);
        hide.start();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = Icons.smooth(graphics);
        g.setColor(Theme.isDark() ? new Color(0x303030) : Theme.INK);
        g.fillRoundRect(0, 0, getWidth(), getHeight(), 28, 28);
        g.dispose();
        super.paintComponent(graphics);
    }
}
