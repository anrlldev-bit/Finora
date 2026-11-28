package view;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.time.YearMonth;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import service.NotificationService.Notice;

/** Header: page title and description, month selector, notifications, theme, avatar. */
class TopNavigation extends JPanel {
    private final JLabel title = Ui.label("", 24f, Font.BOLD, Theme.text());
    private final JLabel subtitle = Ui.muted("");
    private final JButton monthLabel;
    private final JPanel monthPill;
    private final IconButton bell;
    private final JButton avatar;
    private List<Notice> notices = List.of();
    private final JPanel pageActions = new JPanel(new java.awt.BorderLayout());

    TopNavigation(Consumer<Integer> shiftMonth, Runnable thisMonth, Consumer<String> navigate,
                  Runnable toggleTheme) {
        super(new java.awt.BorderLayout(Theme.GAP, 0));
        setBackground(Theme.background());
        setBorder(BorderFactory.createEmptyBorder(Theme.LG, Theme.XL, Theme.MD, Theme.XL));

        IconButton previous = new IconButton("left", "Previous month", Theme.CONTROL_HEIGHT, () -> shiftMonth.accept(-1));
        previous.setName("previousMonth");
        IconButton next = new IconButton("right", "Next month", Theme.CONTROL_HEIGHT, () -> shiftMonth.accept(1));
        next.setName("nextMonth");
        monthLabel = Ui.button("", thisMonth);
        monthLabel.setName("monthLabel");
        monthLabel.setToolTipText("Back to the current month");
        monthLabel.setPreferredSize(new Dimension(150, Theme.CONTROL_HEIGHT));
        monthPill = Ui.inline(previous, monthLabel, next);

        bell = new IconButton("bell", "Notifications", Theme.CONTROL_HEIGHT, this::showNotices);
        IconButton theme = new IconButton(Theme.isDark() ? "sun" : "moon",
                Theme.isDark() ? "Light mode" : "Dark mode", Theme.CONTROL_HEIGHT, toggleTheme);
        theme.setName("themeToggle");
        avatar = new JButton();
        avatar.setName("avatar");
        avatar.putClientProperty("JButton.buttonType", "borderless");
        avatar.putClientProperty("FlatLaf.style", "margin: 0,0,0,0");
        avatar.setPreferredSize(new Dimension(Theme.CONTROL_HEIGHT, Theme.CONTROL_HEIGHT));
        avatar.addActionListener(e -> navigate.accept("Settings"));

        JPanel actions = new JPanel(new GridBagLayout());
        actions.setOpaque(false);
        pageActions.setOpaque(false);
        actions.add(Ui.inline(pageActions, monthPill, bell, theme, avatar));
        add(Ui.column(title, subtitle), java.awt.BorderLayout.CENTER);
        add(actions, java.awt.BorderLayout.EAST);
        this.navigate = navigate;
    }

    private final Consumer<String> navigate;

    void show(String page, String description, YearMonth month, boolean monthMatters,
              List<Notice> current, String userName, javax.swing.JComponent extra) {
        pageActions.removeAll();
        pageActions.setVisible(extra != null);
        if (extra != null) {
            level(extra);
            pageActions.add(extra);
        }
        revalidate();
        repaint();
        title.setText(page);
        subtitle.setText(description);
        monthLabel.setText(month.format(BasePanel.MONTH));
        monthPill.setVisible(monthMatters);
        notices = current;
        bell.setToolTipText(current.isEmpty() ? "No notifications" : current.size() + " notification(s)");
        bell.setIcon(new javax.swing.Icon() {
            @Override
            public void paintIcon(java.awt.Component c, Graphics graphics, int x, int y) {
                Icons.line("bell", Theme.text()).paintIcon(c, graphics, x, y);
                if (!current.isEmpty()) {
                    Graphics2D g = Icons.smooth(graphics);
                    g.setColor(Theme.EXPENSE_FILL);
                    g.fillOval(x + 11, y, 7, 7);
                    g.dispose();
                }
            }

            @Override
            public int getIconWidth() {
                return 18;
            }

            @Override
            public int getIconHeight() {
                return 18;
            }
        });
        avatar.setIcon(Icons.text(userName.substring(0, 1).toUpperCase(java.util.Locale.ROOT),
                Theme.isDark() ? Theme.LIME : Theme.INK, Theme.isDark() ? Theme.INK : Theme.LIME, 36));
        avatar.setToolTipText(userName + ": profile and preferences");
        avatar.getAccessibleContext().setAccessibleName("Profile");
    }

    /** Gives every button and drop-down in the header the same height. */
    private static void level(java.awt.Component component) {
        if (component instanceof javax.swing.JComboBox<?> combo) {
            // Buttons paint 1px inside their bounds for the focus ring; combos do not.
            combo.setPreferredSize(null);
            combo.setPreferredSize(new Dimension(combo.getPreferredSize().width, Theme.CONTROL_HEIGHT - 2));
        } else if (component instanceof javax.swing.AbstractButton) {
            // FlatLaf raises the height and still sizes the width to the text.
            ((javax.swing.JComponent) component).putClientProperty("JComponent.minimumHeight",
                    Theme.CONTROL_HEIGHT);
        } else if (component instanceof java.awt.Container container) {
            for (java.awt.Component child : container.getComponents()) {
                level(child);
            }
        }
    }

    private void showNotices() {
        JPopupMenu menu = new JPopupMenu();
        menu.setName("notifications");
        menu.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.border()),
                BorderFactory.createEmptyBorder(Theme.SM, Theme.SM, Theme.SM, Theme.SM)));
        if (notices.isEmpty()) {
            JMenuItem none = new JMenuItem("You're all caught up.");
            none.setEnabled(false);
            menu.add(none);
        }
        for (Notice notice : notices) {
            JMenuItem item = new JMenuItem(notice.title() + "  ·  " + notice.detail());
            item.putClientProperty("html.disable", Boolean.TRUE);
            Color dot = notice.urgent() ? Theme.EXPENSE_FILL : Theme.WARNING_FILL;
            item.setIcon(Icons.text("!", dot, Theme.INK, 18));
            item.addActionListener(e -> navigate.accept(notice.page()));
            menu.add(item);
        }
        menu.show(bell, bell.getWidth() - menu.getPreferredSize().width, bell.getHeight() + 6);
    }
}
