package view;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;

/** Responsive layout building blocks shared by every screen. */
final class Layouts {

    private Layouts() {
    }

    /**
     * Cards side by side in weighted columns. Below stackBelow pixels the row wraps
     * to wrapColumns equal columns.
     */
    static JPanel row(int stackBelow, int wrapColumns, int[] weights, JComponent... parts) {
        JPanel panel = new JPanel(new Weighted(stackBelow, wrapColumns, weights));
        panel.setOpaque(false);
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (JComponent part : parts) {
            panel.add(part);
        }
        return panel;
    }

    /** Equal cards, as many per line as fit, never more than maxColumns. */
    static JPanel grid(int minWidth, int maxColumns, java.util.List<? extends JComponent> parts) {
        JPanel panel = new JPanel(new Wrapping(minWidth, maxColumns));
        panel.setOpaque(false);
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        parts.forEach(panel::add);
        return panel;
    }

    private abstract static class Base implements LayoutManager {
        private int lastHeight = -1;

        abstract int arrange(Container target, int width, boolean apply);

        @Override
        public void layoutContainer(Container target) {
            int height = arrange(target, target.getWidth(), true);
            if (height != lastHeight) {
                lastHeight = height;
                // Deferred: a revalidate made during validation would be lost.
                SwingUtilities.invokeLater(((JComponent) target)::revalidate);
            }
        }

        @Override
        public Dimension preferredLayoutSize(Container target) {
            int width = target.getWidth() > 0 ? target.getWidth() : 1100;
            return new Dimension(320, arrange(target, width, false));
        }

        @Override
        public Dimension minimumLayoutSize(Container target) {
            return preferredLayoutSize(target);
        }

        @Override
        public void addLayoutComponent(String name, Component component) {
        }

        @Override
        public void removeLayoutComponent(Component component) {
        }

        /** Places one line of equal-height cells and returns its height. */
        static int line(Container target, int from, int[] widths, int y, boolean apply) {
            int height = 0;
            for (int i = 0; i < widths.length; i++) {
                Component c = target.getComponent(from + i);
                // Wrapping children need their width before they can report a height.
                if (apply) {
                    c.setSize(widths[i], c.getHeight());
                }
                height = Math.max(height, c.getPreferredSize().height);
            }
            int x = 0;
            for (int i = 0; apply && i < widths.length; i++) {
                target.getComponent(from + i).setBounds(x, y, widths[i], height);
                x += widths[i] + Theme.GAP;
            }
            return height;
        }

        static int[] equal(int width, int columns, int count) {
            int[] widths = new int[count];
            java.util.Arrays.fill(widths, (width - Theme.GAP * (columns - 1)) / columns);
            return widths;
        }
    }

    private static final class Weighted extends Base {
        private final int stackBelow;
        private final int wrapColumns;
        private final int[] weights;

        Weighted(int stackBelow, int wrapColumns, int[] weights) {
            this.stackBelow = stackBelow;
            this.wrapColumns = wrapColumns;
            this.weights = weights;
        }

        @Override
        int arrange(Container target, int width, boolean apply) {
            int count = target.getComponentCount();
            if (width >= stackBelow) {
                int total = java.util.Arrays.stream(weights).sum();
                int usable = width - Theme.GAP * (count - 1);
                int[] widths = new int[count];
                int used = 0;
                for (int i = 0; i < count; i++) {
                    widths[i] = i == count - 1 ? usable - used : usable * weights[i] / total;
                    used += widths[i];
                }
                return line(target, 0, widths, 0, apply);
            }
            return wrap(target, width, wrapColumns, apply);
        }
    }

    private static final class Wrapping extends Base {
        private final int minWidth;
        private final int maxColumns;

        Wrapping(int minWidth, int maxColumns) {
            this.minWidth = minWidth;
            this.maxColumns = maxColumns;
        }

        @Override
        int arrange(Container target, int width, boolean apply) {
            int fit = Math.max(1, (width + Theme.GAP) / (minWidth + Theme.GAP));
            return wrap(target, width, Math.min(fit, maxColumns), apply);
        }
    }

    private static int wrap(Container target, int width, int columns, boolean apply) {
        int y = 0;
        for (int start = 0; start < target.getComponentCount(); start += columns) {
            int count = Math.min(columns, target.getComponentCount() - start);
            y += Base.line(target, start, Base.equal(width, columns, count), y, apply) + Theme.GAP;
        }
        return Math.max(0, y - Theme.GAP);
    }

    /** Vertically scrolling page content that follows the viewport width. */
    static class Page extends JPanel implements Scrollable {
        Page() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(Theme.XS, Theme.XL, Theme.XL, Theme.XL));
        }

        void block(JComponent block) {
            Ui.add(this, block, getComponentCount() > 0 ? Theme.GAP : 0);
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
}
