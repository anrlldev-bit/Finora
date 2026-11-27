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
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import model.User;

/** Fixed sidebar: brand, pages with a sliding lime marker, account and sign out. */
class NavigationSidebar extends JPanel {
    private final Map<String, JToggleButton> items = new LinkedHashMap<>();
    private final JPanel menu = Ui.column();
    private final JLabel account = Ui.label("", Theme.BODY, Font.BOLD, Theme.text());
    private final JLabel detail = Ui.muted("Local account");
    private String selected;
    private double markerY = -1;
    private Timer slide;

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
                + "; borderWidth: 0; margin: 10,14,10,10; focusWidth: 1";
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

        JToggleButton out = new JToggleButton("Log out", Icons.line("logout", Theme.muted()));
        out.setName("logout");
        out.setIconTextGap(Theme.MD);
        out.setHorizontalAlignment(SwingConstants.LEFT);
        out.putClientProperty("FlatLaf.style", style);
        out.addActionListener(e -> {
            out.setSelected(false);
            Ui.run(this, signOut);
        });

        JPanel bottom = new JPanel(new BorderLayout(0, Theme.MD));
        bottom.setOpaque(false);
        bottom.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.border()));
        JPanel who = Ui.column(account, detail);
        who.setBorder(BorderFactory.createEmptyBorder(Theme.MD, Theme.SM, 0, 0));
        bottom.add(who, BorderLayout.CENTER);
        bottom.add(out, BorderLayout.SOUTH);

        add(top, BorderLayout.NORTH);
        add(bottom, BorderLayout.SOUTH);
    }

    void select(String name) {
        selected = name;
        items.get(name).setSelected(true);
        if (slide != null) {
            slide.stop();
        }
        slide = new Timer(15, e -> {
            double target = markerTarget();
            markerY = markerY < 0 || Math.abs(target - markerY) < 1 ? target : markerY + (target - markerY) * 0.3;
            repaint();
            if (markerY == target) {
                slide.stop();
            }
        });
        slide.start();
    }

    private double markerTarget() {
        JToggleButton item = items.get(selected);
        return SwingUtilities.convertPoint(item, 0, item.getHeight() / 2, this).y;
    }

    void showUser(User user) {
        account.setText(user.getName());
        account.setIcon(Icons.text(user.getName().substring(0, 1).toUpperCase(java.util.Locale.ROOT),
                Theme.LIME, Theme.INK, 32));
        account.setIconTextGap(Theme.SM);
        detail.setText("Local account  ·  " + user.getCurrency().name());
    }

    @Override
    protected void paintChildren(Graphics graphics) {
        super.paintChildren(graphics);
        if (markerY >= 0) {
            Graphics2D g = Icons.smooth(graphics);
            g.setColor(Theme.LIME);
            g.fillRoundRect(4, (int) markerY - 11, 5, 22, 5, 5);
            g.dispose();
        }
    }
}
