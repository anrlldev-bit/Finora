package view;

import exception.FinoraException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.function.Function;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JTextField;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import view.MainFrame.BasePanel;
import view.Theme.Icons;
import view.Ui.IconButton;

/** Fungsi pembuat teks dan wadah sederhana, serta penanganan aksi yang aman. */
final class Ui {

    private Ui() {
    }

    /** Label dengan ukuran, gaya, dan warna tertentu. */
    static JLabel label(String text, float size, int style, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(style, size));
        label.setForeground(color);
        // Teks dari pengguna tidak boleh ditampilkan sebagai HTML.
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

    /** Tombol sekunder (bergaris tepi). */
    static JButton button(String text, Runnable action) {
        JButton button = new JButton(text);
        button.setName(text);
        button.putClientProperty("FlatLaf.style", "margin: 7,16,7,16; focusWidth: 1");
        button.addActionListener(e -> run(button, action));
        return button;
    }

    /**
     * Menjalankan aksi pengguna; setiap kegagalan menjadi dialog yang mudah dibaca, bukan membuat
     * aplikasi berhenti.
     */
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

    /** Menambahkan ke kolom dengan jarak di atasnya, dengan semua elemen rata kiri. */
    static void add(JPanel column, JComponent part, int gap) {
        if (gap > 0) {
            column.add(Box.createVerticalStrut(gap));
        }
        part.setAlignmentX(Component.LEFT_ALIGNMENT);
        column.add(part);
    }

    /** Menjaga konten pada tinggi aslinya saat wadahnya lebih tinggi. */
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

    /** Komponen dasar tata letak responsif yang dipakai semua layar. */
    final static class Layouts {

        private Layouts() {
        }

        /**
         * Kartu berjajar dalam kolom berbobot. Di bawah lebar stackBelow piksel, baris dibungkus
         * menjadi wrapColumns kolom yang sama lebar.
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

        /**
         * Kartu berukuran sama, sebanyak yang muat per baris, tetapi tidak lebih dari maxColumns.
         */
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
                    // Ditunda: revalidate yang dipanggil saat proses validasi akan hilang.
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

            /** Menempatkan satu baris sel dengan tinggi sama dan mengembalikan tingginya. */
            static int line(Container target, int from, int[] widths, int y, boolean apply) {
                int height = 0;
                for (int i = 0; i < widths.length; i++) {
                    Component c = target.getComponent(from + i);
                    // Komponen yang membungkus baris perlu mengetahui lebarnya sebelum dapat
                    // menghitung tingginya.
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

        /** Tata letak kolom dengan lebar berbobot. */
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

        /** Tata letak yang memindahkan kartu ke baris baru jika sempit. */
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

        /** Konten halaman yang digulir secara vertikal dan mengikuti lebar viewport. */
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

    /** Tombol aksi utama berbentuk kapsul berwarna lime. */
    static class PrimaryButton extends JButton {
        PrimaryButton(String text, Runnable action) {
            super(text);
            setName(text);
            setFont(Theme.font(java.awt.Font.BOLD, Theme.BODY));
            putClientProperty("FlatLaf.style", "background: #C6FF00; foreground: #111111;"
                    + "hoverBackground: #B4EB00; pressedBackground: #A2D400; borderWidth: 0;"
                    + "focusWidth: 1; margin: 9,18,9,18");
            addActionListener(e -> Ui.run(this, action));
        }
    }

    /** Tombol bulat berisi ikon saja, dengan tooltip dan nama aksesibilitas. */
    static class IconButton extends JButton {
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

    /** Drop-down berbentuk kapsul; fungsi label menentukan tampilan setiap item. */
    static class FilterDropdown<T> extends JComboBox<T> {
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

    /** Check box yang digambar sebagai sakelar nyala/mati. */
    static class ToggleSwitch extends JCheckBox {
        ToggleSwitch(String text) {
            super(text);
            setOpaque(false);
            setIconTextGap(Theme.MD);
            setIcon(new Track(false));
            setSelectedIcon(new Track(true));
        }

        private final class Track implements Icon {
            private final boolean on;

            Track(boolean on) {
                this.on = on;
            }

            @Override
            public void paintIcon(Component c, Graphics graphics, int x, int y) {
                Graphics2D g = Icons.smooth(graphics);
                g.setColor(on ? Theme.LIME : Theme.isDark() ? Theme.INK_SOFT : new java.awt.Color(0xDCDCE0));
                g.fillRoundRect(x, y, 40, 22, 22, 22);
                g.setColor(on ? Theme.INK : java.awt.Color.WHITE);
                g.fillOval(x + (on ? 21 : 3), y + 3, 16, 16);
                if (isFocusOwner()) {
                    g.setColor(Theme.NEUTRAL);
                    g.drawRoundRect(x, y, 39, 21, 22, 22);
                }
                g.dispose();
            }

            @Override
            public int getIconWidth() {
                return 40;
            }

            @Override
            public int getIconHeight() {
                return 22;
            }
        }
    }

    /** Ikon, judul, dan petunjuk di tengah untuk bagian yang belum memiliki data. */
    static class EmptyState extends JPanel {
        EmptyState(String headline, String hint) {
            this("wallet", headline, hint);
        }

        EmptyState(String icon, String headline, String hint) {
            super(new GridBagLayout());
            setOpaque(false);
            GridBagConstraints c = new GridBagConstraints();
            c.gridx = 0;
            c.insets = new Insets(Theme.XS, 0, Theme.XS, 0);
            add(new JLabel(Icons.disc(icon, Theme.soft(), Theme.muted(), 52)), c);
            add(Ui.heading(headline), c);
            add(Ui.muted(hint), c);
            setPreferredSize(new java.awt.Dimension(260, 160));
        }
    }

    /** Progress bar membulat yang terisi dari nol saat pertama kali ditampilkan. */
    static class AnimatedProgress extends JComponent {
        private static final int MILLIS = 450;
        private final double percent;
        private final Color fill;
        private final Color track;
        private Timer timer;
        private long start;
        private double shown;

        AnimatedProgress(double percent, Color fill) {
            this(percent, fill, Theme.soft());
        }

        AnimatedProgress(double percent, Color fill, Color track) {
            this.percent = Math.max(0, Math.min(100, percent));
            this.fill = fill;
            this.track = track;
            setPreferredSize(new Dimension(80, 8));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 8));
            setToolTipText(Math.round(this.percent) + "% progress");
        }

        /** Animasi dimulai saat komponen ditampilkan. */
        @Override
        public void addNotify() {
            super.addNotify();
            start = System.currentTimeMillis();
            timer = new Timer(16, e -> {
                double t = Math.min(1, (System.currentTimeMillis() - start) / (double) MILLIS);
                shown = percent * (1 - Math.pow(1 - t, 3));
                repaint();
                if (t >= 1) {
                    timer.stop();
                }
            });
            timer.start();
        }

        /** Animasi dihentikan saat komponen dilepas agar timer tidak terus berjalan. */
        @Override
        public void removeNotify() {
            timer.stop();
            super.removeNotify();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = Icons.smooth(graphics);
            int h = 8;
            int y = (getHeight() - h) / 2;
            g.setColor(track);
            g.fillRoundRect(0, y, getWidth(), h, h, h);
            if (shown > 0) {
                g.setColor(fill);
                g.fillRoundRect(0, y, Math.max(h, (int) Math.round(getWidth() * shown / 100)), h, h, h);
            }
            g.dispose();
        }
    }

    /**
     * Input tanggal dengan kalender popup. Pengetikan YYYY-MM-DD tetap bisa dipakai; service yang
     * memvalidasi teksnya. Memilih hari akan memicu action listener kolom ini. Mengklik judul bulan
     * membuka pemilih bulan dan tahun.
     */
    static class DateField extends JTextField {
        private static final int WIDTH = 296;
        private static final int HEIGHT = 330;

        private final JPopupMenu popup = new JPopupMenu();
        private YearMonth shown = YearMonth.now();
        private boolean choosingMonth;

        DateField() {
            super(10);
            putClientProperty("JTextField.placeholderText", "Pick a date");
            IconButton open = new IconButton("calendar", "Open calendar", 28, this::openCalendar);
            open.putClientProperty("JButton.buttonType", "borderless");
            putClientProperty("JTextField.trailingComponent", open);
            setPreferredSize(new Dimension(160, Theme.CONTROL_HEIGHT));
            popup.setName("calendar");
        }

        /** Menampilkan popup kalender di bawah kolom. */
        private void openCalendar() {
            try {
                shown = YearMonth.from(LocalDate.parse(getText().trim()));
            } catch (DateTimeParseException e) {
                shown = YearMonth.now(); // kosong atau belum selesai diketik: mulai dari hari ini
            }
            choosingMonth = false;
            popup.setBackground(Theme.surface());
            popup.setBorder(BorderFactory.createLineBorder(Theme.border()));
            fill();
            popup.show(this, 0, getHeight() + 6);
        }

        private void fill() {
            JPanel body = new JPanel(new BorderLayout(0, Theme.MD));
            body.setBackground(Theme.surface());
            body.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
            body.setPreferredSize(new Dimension(WIDTH, HEIGHT));
            body.add(header(), BorderLayout.NORTH);
            body.add(choosingMonth ? months() : days(), BorderLayout.CENTER);
            body.add(footer(), BorderLayout.SOUTH);
            popup.removeAll();
            popup.add(body);
            popup.pack();
            popup.revalidate();
            popup.repaint();
        }

        private JComponent header() {
            int step = choosingMonth ? 12 : 1;
            String unit = choosingMonth ? "year" : "month";
            IconButton previous = new IconButton("left", "Previous " + unit, 32, () -> move(-step));
            IconButton next = new IconButton("right", "Next " + unit, 32, () -> move(step));
            previous.setRequestFocusEnabled(false);
            next.setRequestFocusEnabled(false);

            Cell title = new Cell(choosingMonth ? String.valueOf(shown.getYear()) : shown.format(BasePanel.MONTH),
                    false, false, () -> {
                choosingMonth = !choosingMonth;
                fill();
            });
            title.setFont(Theme.font(Font.BOLD, 14));
            title.setToolTipText(choosingMonth ? "Back to days" : "Choose month and year");

            JPanel header = new JPanel(new BorderLayout(Theme.SM, 0));
            header.setOpaque(false);
            header.add(previous, BorderLayout.WEST);
            header.add(title, BorderLayout.CENTER);
            header.add(next, BorderLayout.EAST);
            return header;
        }

        private void move(int months) {
            shown = shown.plusMonths(months);
            fill();
        }

        /** Kisi hari dalam satu bulan. */
        private JComponent days() {
            JPanel grid = new JPanel(new GridLayout(7, 7, 2, 2));
            grid.setOpaque(false);
            for (String name : new String[]{"Mo", "Tu", "We", "Th", "Fr", "Sa", "Su"}) {
                JLabel label = Ui.label(name, 11f, Font.BOLD, Theme.muted());
                label.setHorizontalAlignment(SwingConstants.CENTER);
                grid.add(label);
            }
            int blanks = shown.atDay(1).getDayOfWeek().getValue() - 1;
            for (int i = 0; i < blanks; i++) {
                grid.add(new JLabel());
            }
            String selected = getText().trim();
            for (int day = 1; day <= shown.lengthOfMonth(); day++) {
                LocalDate date = shown.atDay(day);
                Cell cell = new Cell(String.valueOf(day), date.toString().equals(selected),
                        date.equals(LocalDate.now()), () -> pick(date.toString()));
                cell.setName("day:" + date);
                grid.add(cell);
            }
            // Enam minggu penuh membuat tinggi popup sama untuk setiap bulan.
            for (int i = blanks + shown.lengthOfMonth(); i < 42; i++) {
                grid.add(new JLabel());
            }
            return grid;
        }

        private JComponent months() {
            JPanel grid = new JPanel(new GridLayout(4, 3, Theme.SM, Theme.SM));
            grid.setOpaque(false);
            for (Month month : Month.values()) {
                YearMonth value = YearMonth.of(shown.getYear(), month);
                grid.add(new Cell(month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH), value.equals(shown),
                        value.equals(YearMonth.now()), () -> {
                    shown = value;
                    choosingMonth = false;
                    fill();
                }));
            }
            return grid;
        }

        private JComponent footer() {
            JButton today = Ui.button("Today", () -> pick(LocalDate.now().toString()));
            JButton clear = Ui.button("Clear", () -> pick(""));
            today.setRequestFocusEnabled(false);
            clear.setRequestFocusEnabled(false);
            JPanel footer = new JPanel(new GridLayout(1, 2, Theme.SM, 0));
            footer.setOpaque(false);
            footer.add(clear);
            footer.add(today);
            return footer;
        }

        private void pick(String value) {
            popup.setVisible(false);
            setText(value);
            postActionEvent();
        }

        /**
         * Sel berbentuk kapsul: lime jika dipilih, bergaris tepi untuk hari ini, dan berwarna
         * lembut saat disorot.
         */
        private static final class Cell extends JButton {
            private final boolean chosen;
            private final boolean current;

            Cell(String text, boolean chosen, boolean current, Runnable action) {
                super(text);
                this.chosen = chosen;
                this.current = current;
                setContentAreaFilled(false);
                setBorderPainted(false);
                setFocusPainted(false);
                setRequestFocusEnabled(false);
                setRolloverEnabled(true);
                setMargin(new java.awt.Insets(0, 0, 0, 0));
                setBorder(BorderFactory.createEmptyBorder());
                setFont(Theme.font(chosen || current ? Font.BOLD : Font.PLAIN, Theme.CAPTION));
                addActionListener(e -> action.run());
            }

            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = Icons.smooth(graphics);
                int height = Math.min(getHeight(), 34);
                int width = getText().length() <= 2 ? Math.min(getWidth(), height) : getWidth();
                int x = (getWidth() - width) / 2;
                int y = (getHeight() - height) / 2;
                Color fill = chosen ? Theme.LIME : getModel().isRollover() ? Theme.soft() : null;
                if (fill != null) {
                    g.setColor(fill);
                    g.fillRoundRect(x, y, width, height, height, height);
                }
                if (!chosen && (current || isFocusOwner())) {
                    g.setColor(Theme.incomeLine());
                    g.drawRoundRect(x, y, width - 1, height - 1, height, height);
                }
                g.setFont(getFont());
                g.setColor(chosen ? Theme.INK : Theme.text());
                var metrics = g.getFontMetrics();
                g.drawString(getText(), (getWidth() - metrics.stringWidth(getText())) / 2,
                        (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent());
                g.dispose();
            }
        }
    }
}
