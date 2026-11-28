package view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import model.User;

/** Fixed sidebar: brand, pages, account and sign out. */
class NavigationSidebar extends JPanel {
    private final Map<String, JToggleButton> items = new LinkedHashMap<>();
    private final JPanel menu = Ui.column();
    private final JLabel account = Ui.label("", Theme.BODY, Font.BOLD, Theme.text());
    private final JLabel detail = Ui.muted("Local account");
    private final JLabel avatar = new JLabel();

    NavigationSidebar(List<String> pages, Consumer<String> navigate, Runnable signOut) {
        super(new BorderLayout());
        setBackground(Theme.surface());
        setPreferredSize(new Dimension(Theme.SIDEBAR_WIDTH, 0));
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.border()),
                BorderFactory.createEmptyBorder(Theme.XL, Theme.GAP, Theme.GAP, Theme.GAP)));

        JLabel brand = Ui.label("Finora", 20f, Font.BOLD, Theme.text());
        brand.setIcon(Icons.disc("up", Theme.LIME, Theme.INK, 34));
        brand.setIconTextGap(Theme.MD);
        brand.setBorder(BorderFactory.createEmptyBorder(0, Theme.SM, Theme.XL, 0));

        String style = "background: " + Theme.hex(Theme.surface()) + "; foreground: " + Theme.hex(Theme.muted())
                + "; hoverBackground: " + Theme.hex(Theme.soft()) + "; selectedBackground: "
                + Theme.hex(Theme.isDark() ? Theme.INK_SOFT : Theme.INK)
                + "; borderWidth: 0; margin: 10,14,10,10; focusWidth: 0; innerFocusWidth: 0; focusedBackground: "
                + Theme.hex(Theme.soft());
        ButtonGroup group = new ButtonGroup();
        for (String name : pages) {
            JToggleButton item = new JToggleButton(name) {
                @Override
                protected void fireStateChanged() {
                    super.fireStateChanged();
                    java.awt.Color ink = isSelected() ? java.awt.Color.WHITE : Theme.muted();
                    setForeground(ink);
                    setIcon(Icons.line(name, isSelected() ? Theme.LIME : ink));
                }
            };
            item.setName("nav:" + name);
            item.setIcon(Icons.line(name, Theme.muted()));
            item.setIconTextGap(Theme.MD);
            item.setHorizontalAlignment(SwingConstants.LEFT);
            item.putClientProperty("FlatLaf.style", style);
            item.addActionListener(e -> navigate.accept(name));
            item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            group.add(item);
            items.put(name, item);
            Ui.add(menu, item, Theme.XS);
        }

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(brand, BorderLayout.NORTH);
        top.add(menu, BorderLayout.CENTER);

        JButton open = new JButton();
        open.setName("account");
        open.setLayout(new BorderLayout(Theme.SM, 0));
        open.add(avatar, BorderLayout.WEST);
        open.add(Ui.column(account, detail), BorderLayout.CENTER);
        open.setToolTipText("Profile and settings");
        open.getAccessibleContext().setAccessibleName("Profile and settings");
        open.putClientProperty("JButton.buttonType", "borderless");
        open.putClientProperty("FlatLaf.style", "margin: 0,0,0,0; arc: 14");
        open.addActionListener(e -> navigate.accept("Settings"));
        IconButton out = new IconButton("logout", "Log out", 32, signOut);
        out.setName("logout");

        JPanel bottom = new JPanel(new BorderLayout(Theme.XS, 0)) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = Icons.smooth(graphics);
                g.setColor(Theme.soft());
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 24, 24);
                g.dispose();
            }
        };
        bottom.setOpaque(false);
        bottom.setBorder(BorderFactory.createEmptyBorder(8, 6, 8, 8));
        bottom.add(open, BorderLayout.CENTER);
        JPanel side = new JPanel(new java.awt.GridBagLayout());
        side.setOpaque(false);
        side.add(out);
        bottom.add(side, BorderLayout.EAST);

        add(top, BorderLayout.NORTH);
        add(bottom, BorderLayout.SOUTH);
    }

    void select(String name) {
        items.get(name).setSelected(true);
    }

    void showUser(User user) {
        account.setText(user.getName());
        avatar.setIcon(Icons.text(user.getName().substring(0, 1).toUpperCase(java.util.Locale.ROOT),
                Theme.LIME, Theme.INK, 36));
        detail.setText("Local  ·  " + user.getCurrency().name());
    }
}
