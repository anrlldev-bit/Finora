package view;

import exception.FinoraException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.RootPaneContainer;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import model.Category;

/** Small reusable widgets shared by all screens. */
final class Ui {

    private Ui() {
    }

    // ---- text and buttons ----

    static JLabel label(String text, float size, int style, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(style, size));
        label.setForeground(color);
        // User text must never be rendered as HTML.
        label.putClientProperty("html.disable", Boolean.TRUE);
        return label;
    }

    static JLabel title(String text) {
        return label(text, 15f, Font.BOLD, Theme.text());
    }

    static JLabel muted(String text) {
        return label(text, 12f, Font.PLAIN, Theme.muted());
    }

    static JButton button(String text, Runnable action) {
        JButton button = new JButton(text);
        button.setName(text);
        button.addActionListener(e -> run(button, action));
        return button;
    }

    static JButton primary(String text, Runnable action) {
        JButton button = button(text, action);
        button.putClientProperty("FlatLaf.style",
                "background: #047857; foreground: #FFFFFF; hoverBackground: #036348;"
                        + "pressedBackground: #02503A; borderWidth: 0; margin: 6,14,6,14");
        return button;
    }

    // ---- error handling ----

    /** Runs a user action; every failure becomes a readable dialog instead of a crash. */
    static boolean run(Component parent, Runnable action) {
        try {
            action.run();
            return true;
        } catch (FinoraException e) {
            error(parent, e.getMessage());
        } catch (RuntimeException e) {
            e.printStackTrace();
            error(parent, "Unexpected error: " + e.getMessage());
        }
        return false;
    }

    static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Finora", JOptionPane.ERROR_MESSAGE);
    }

    static boolean confirm(Component parent, String title, String message) {
        return JOptionPane.showConfirmDialog(parent, message, title, JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    /** A short success or warning message at the bottom of the window. */
    static void toast(Component source, String message, Color color) {
        Component root = source instanceof RootPaneContainer ? source
                : SwingUtilities.getWindowAncestor(source);
        if (!(root instanceof RootPaneContainer container)) {
            return;
        }
        JLayeredPane layers = container.getLayeredPane();
        for (Component old : layers.getComponentsInLayer(JLayeredPane.POPUP_LAYER)) {
            if ("toast".equals(old.getName())) {
                layers.remove(old);
            }
        }
        JLabel toast = new JLabel(message, SwingConstants.CENTER);
        toast.setName("toast");
        toast.putClientProperty("html.disable", Boolean.TRUE);
        toast.setOpaque(true);
        toast.setBackground(color);
        toast.setForeground(Theme.isDark() ? Theme.NAVY : Color.WHITE);
        toast.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        Dimension size = toast.getPreferredSize();
        int width = Math.min(size.width, layers.getWidth() - 32);
        toast.setBounds(layers.getWidth() - width - 20, layers.getHeight() - size.height - 20,
                width, size.height);
        layers.add(toast, JLayeredPane.POPUP_LAYER);
        layers.repaint();
        Timer timer = new Timer(3500, e -> {
            layers.remove(toast);
            layers.repaint();
        });
        timer.setRepeats(false);
        timer.start();
    }

    static void success(Component source, String message) {
        toast(source, message, Theme.income());
    }

    // ---- layout ----

    /** Rounded card with a soft shadow. */
    static class Card extends JPanel {
        Card() {
            super(new BorderLayout(8, 8));
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(16, 18, 20, 18));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(0, 0, 0, Theme.isDark() ? 45 : 14));
            g2.fillRoundRect(1, 3, getWidth() - 2, getHeight() - 3, 18, 18);
            g2.setColor(Theme.surface());
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 4, 16, 16);
            g2.setColor(Theme.border());
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 4, 16, 16);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    static Card card(String title, JComponent body) {
        Card card = new Card();
        card.add(title(title), BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    /** Equal-width columns that drop to fewer columns when the window narrows. */
    static class Grid extends JPanel {
        private static final int GAP = 14;
        private final int minColumnWidth;
        private final int maxColumns;
        private int lastHeight;

        Grid(int minColumnWidth, int maxColumns) {
            super(null);
            this.minColumnWidth = minColumnWidth;
            this.maxColumns = maxColumns;
            setOpaque(false);
            setAlignmentX(LEFT_ALIGNMENT);
        }

        private int columns(int width) {
            int fit = Math.max(1, (width + GAP) / (minColumnWidth + GAP));
            return Math.min(Math.min(fit, maxColumns), Math.max(1, getComponentCount()));
        }

        private int place(int width, boolean apply) {
            int columns = columns(width);
            int cell = (width - GAP * (columns - 1)) / columns;
            int y = 0;
            for (int start = 0; start < getComponentCount(); start += columns) {
                int end = Math.min(start + columns, getComponentCount());
                int height = 0;
                for (int i = start; i < end; i++) {
                    height = Math.max(height, getComponent(i).getPreferredSize().height);
                }
                for (int i = start; apply && i < end; i++) {
                    getComponent(i).setBounds((i - start) * (cell + GAP), y, cell, height);
                }
                y += height + GAP;
            }
            return Math.max(0, y - GAP);
        }

        @Override
        public void doLayout() {
            int height = place(getWidth(), true);
            if (height != lastHeight) {
                lastHeight = height;
                // Deferred: a revalidate made during validation would be lost.
                SwingUtilities.invokeLater(this::revalidate);
            }
        }

        @Override
        public Dimension getPreferredSize() {
            int width = getWidth() > 0 ? getWidth() : minColumnWidth * maxColumns;
            return new Dimension(minColumnWidth, place(width, false));
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }
    }

    /** Flow layout that wraps onto new lines instead of clipping toolbar controls. */
    static class Toolbar extends JPanel {
        Toolbar() {
            super(new FlowLayout(FlowLayout.LEFT, 8, 4) {
                @Override
                public Dimension preferredLayoutSize(java.awt.Container target) {
                    int width = target.getWidth() > 0 ? target.getWidth() : Integer.MAX_VALUE;
                    Insets insets = target.getInsets();
                    int x = getHgap();
                    int y = getVgap();
                    int row = 0;
                    int widest = 0;
                    for (Component c : target.getComponents()) {
                        if (!c.isVisible()) {
                            continue;
                        }
                        Dimension d = c.getPreferredSize();
                        if (x + d.width + getHgap() > width && row > 0) {
                            y += row + getVgap();
                            x = getHgap();
                            row = 0;
                        }
                        x += d.width + getHgap();
                        row = Math.max(row, d.height);
                        widest = Math.max(widest, x);
                    }
                    return new Dimension(widest, y + row + getVgap() + insets.top + insets.bottom);
                }
            });
            setOpaque(false);
            setAlignmentX(LEFT_ALIGNMENT);
        }

        @Override
        public void setBounds(int x, int y, int width, int height) {
            boolean widthChanged = width != getWidth();
            super.setBounds(x, y, width, height);
            if (widthChanged) {
                SwingUtilities.invokeLater(this::revalidate);
            }
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }
    }

    /** Vertical page content that follows the viewport width. */
    static class Page extends JPanel implements Scrollable {
        Page() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(18, 22, 22, 22));
        }

        void addBlock(JComponent block) {
            block.setAlignmentX(LEFT_ALIGNMENT);
            if (getComponentCount() > 0) {
                add(Box.createVerticalStrut(14));
            }
            add(block);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
            return 20;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return visible.height - 40;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    static JPanel column(JComponent... parts) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        for (JComponent part : parts) {
            part.setAlignmentX(Component.LEFT_ALIGNMENT);
            panel.add(part);
            panel.add(Box.createVerticalStrut(4));
        }
        return panel;
    }

    static JPanel row(Component west, Component east) {
        JPanel panel = new JPanel(new BorderLayout(10, 0));
        panel.setOpaque(false);
        panel.add(west, BorderLayout.CENTER);
        panel.add(east, BorderLayout.EAST);
        return panel;
    }

    static JPanel buttons(Component... parts) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        panel.setOpaque(false);
        for (Component part : parts) {
            panel.add(part);
            panel.add(Box.createHorizontalStrut(6));
        }
        return panel;
    }

    static JComponent emptyState(String headline, String hint) {
        JPanel panel = column(title(headline), muted(hint));
        panel.setBorder(BorderFactory.createEmptyBorder(24, 4, 24, 4));
        return panel;
    }

    static JProgressBar progress(double percent, Color color) {
        JProgressBar bar = new JProgressBar(0, 1000);
        bar.setValue((int) Math.round(Math.min(100, percent) * 10));
        bar.setForeground(color);
        bar.setPreferredSize(new Dimension(100, 9));
        return bar;
    }

    /** Round badge showing a category's icon on its colour. */
    static Icon badge(Category category, int size) {
        return badge(category.getIcon(), Color.decode(category.getColor()), size);
    }

    static Icon badge(String symbol, Color color, int size) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setColor(color);
                g2.fillOval(x, y, size, size);
                boolean light = color.getRed() * 299 + color.getGreen() * 587 + color.getBlue() * 114
                        > 150_000;
                g2.setColor(light ? Theme.NAVY : Color.WHITE);
                g2.setFont(new Font("Segoe UI Symbol", Font.PLAIN, size / 2 + 1));
                var metrics = g2.getFontMetrics();
                g2.drawString(symbol, x + (size - metrics.stringWidth(symbol)) / 2,
                        y + (size - metrics.getHeight()) / 2 + metrics.getAscent());
                g2.dispose();
            }

            @Override
            public int getIconWidth() {
                return size;
            }

            @Override
            public int getIconHeight() {
                return size;
            }
        };
    }
}
