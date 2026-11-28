package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

/**
 * Date input with a calendar popup. Typing YYYY-MM-DD still works; the services
 * validate the text. Picking a day fires the field's action listeners.
 * Clicking the month title switches to a month and year chooser.
 */
class DateField extends JTextField {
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

    private void openCalendar() {
        try {
            shown = YearMonth.from(LocalDate.parse(getText().trim()));
        } catch (DateTimeParseException e) {
            shown = YearMonth.now(); // empty or half typed: start at today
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
        // Six full weeks keep the popup the same height for every month.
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

    /** Pill cell: lime when selected, outlined for today, soft on hover. */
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
