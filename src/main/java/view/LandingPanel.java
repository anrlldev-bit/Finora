package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * First screen: editorial headline, a drawn product preview,
 * and what the application does. The preview is an illustration, not user data.
 */
class LandingPanel extends JPanel {

    LandingPanel(boolean hasAccount, Runnable logIn, Runnable signUp) {
        super(new BorderLayout());
        setBackground(Theme.background());
        JLabel brand = Ui.label("Finora", 20f, Font.BOLD, Theme.text());
        brand.setIcon(Icons.disc("up", Theme.LIME, Theme.INK, 34));
        brand.setIconTextGap(Theme.MD);
        JButton login = Ui.button("Log in", logIn);
        login.setName("landingLogin");
        JButton register = new PrimaryButton("Sign up", signUp);
        register.setName("landingSignUp");
        JPanel header = Ui.row(brand, Ui.inline(login, register));
        header.setBorder(BorderFactory.createEmptyBorder(Theme.LG, 48, Theme.MD, 48));

        Layouts.Page page = new Layouts.Page();
        page.setBorder(BorderFactory.createEmptyBorder(Theme.LG, 48, 48, 48));

        JPanel headline = Ui.column(
                Ui.label("Money, finally", 64f, Font.BOLD, Theme.text()),
                Ui.label("in focus.", 64f, Font.BOLD, Theme.text()));
        JButton start = new PrimaryButton(hasAccount ? "Open my finances" : "Create my account",
                hasAccount ? logIn : signUp);
        start.setName("landingStart");
        JPanel pitch = Ui.column(
                Ui.body("Track income and expenses, set budgets and grow your savings."),
                Ui.muted("Everything is stored on this computer. No internet account needed."));
        Ui.add(pitch, Ui.inline(start), Theme.GAP);
        JPanel bottomAligned = new JPanel(new BorderLayout());
        bottomAligned.setOpaque(false);
        bottomAligned.add(pitch, BorderLayout.SOUTH);
        page.block(Layouts.row(900, 1, new int[]{3, 2}, headline, bottomAligned));

        page.block(new Preview());

        page.block(spacer(Ui.label("What you can do", 28f, Font.BOLD, Theme.text())));
        page.block(Layouts.grid(240, 4, List.of(
                feature(Card.Tone.DARK, "Transactions", "Record everything",
                        "Income and expenses with category, date and payment method."),
                feature(Card.Tone.LIGHT, "Budgets", "Stay inside limits",
                        "Monthly and per-category budgets that warn before you overspend."),
                feature(Card.Tone.LIGHT, "Savings Goals", "Reach your goals",
                        "Set a target and a deadline, then add contributions."),
                feature(Card.Tone.LIGHT, "Financial Reports", "See the picture",
                        "Charts by month and category, with CSV export."))));
        page.block(spacer(Ui.muted("Finora  ·  Personal finance for your desktop")));

        JScrollPane scroll = new JScrollPane(page);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getViewport().setBackground(Theme.background());
        add(header, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        SwingUtilities.invokeLater(() -> scroll.getVerticalScrollBar().setValue(0));
    }

    private static JComponent spacer(JComponent content) {
        JPanel panel = Ui.top(content);
        panel.setBorder(BorderFactory.createEmptyBorder(Theme.XL, 0, 0, 0));
        return panel;
    }

    private static Card feature(Card.Tone tone, String icon, String title, String text) {
        boolean dark = tone == Card.Tone.DARK;
        Card card = new Card(tone);
        card.pad(Theme.XL);
        card.add(new JLabel(Icons.disc(icon, dark ? Theme.LIME : Theme.soft(), dark ? Theme.INK : Theme.text(), 44),
                JLabel.LEFT), BorderLayout.NORTH);
        JLabel body = Ui.label("<html><body style='width:170px'>" + text + "</body></html>", Theme.CAPTION,
                Font.PLAIN, dark ? new Color(0xBDBDBD) : Theme.muted());
        body.putClientProperty("html.disable", null);
        JPanel words = Ui.column(Ui.label(title, 17f, Font.BOLD, dark ? Color.WHITE : Theme.text()));
        Ui.add(words, body, Theme.SM);
        card.add(words, BorderLayout.SOUTH);
        card.setPreferredSize(new Dimension(240, 200));
        card.liftOnHover();
        return card;
    }

    /** Product illustration painted on a 1000 x 440 canvas and scaled to the width. */
    private static final class Preview extends JComponent {
        private Timer timer;
        private long start;
        private double progress = 1;

        Preview() {
            setAlignmentX(LEFT_ALIGNMENT);
            getAccessibleContext();
            setToolTipText(null);
        }

        @Override
        public Dimension getPreferredSize() {
            int width = getWidth() > 0 ? getWidth() : 1100;
            return new Dimension(width, (int) (Math.min(width, 1200) * 0.44));
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }

        @Override
        public void setBounds(int x, int y, int width, int height) {
            boolean changed = width != getWidth();
            super.setBounds(x, y, width, height);
            if (changed) {
                SwingUtilities.invokeLater(this::revalidate);
            }
        }

        @Override
        public void addNotify() {
            super.addNotify();
            start = System.currentTimeMillis();
            progress = 0;
            timer = new Timer(16, e -> {
                double t = Math.min(1, (System.currentTimeMillis() - start) / 900.0);
                progress = 1 - Math.pow(1 - t, 3);
                repaint();
                if (t >= 1) {
                    timer.stop();
                }
            });
            timer.start();
        }

        @Override
        public void removeNotify() {
            timer.stop();
            super.removeNotify();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = Icons.smooth(graphics);
            double scale = Math.min(getWidth(), 1200) / 1000.0;
            g.translate((getWidth() - 1000 * scale) / 2, 0);
            g.scale(scale, scale);

            g.setColor(Theme.isDark() ? new Color(0x191919) : new Color(0xE9E9ED));
            g.fillRoundRect(0, 20, 1000, 420, 44, 44);

            // dark balance card with a lime glow
            g.setColor(Theme.INK);
            g.fillRoundRect(24, 44, 290, 180, 30, 30);
            g.setPaint(new java.awt.RadialGradientPaint(300, 220, 230, new float[]{0f, 1f},
                    new Color[]{new Color(198, 255, 0, 150), new Color(198, 255, 0, 0)}));
            g.fillRoundRect(24, 44, 290, 180, 30, 30);
            text(g, "Total balance", 48, 80, 13, Font.PLAIN, new Color(0xBDBDBD));
            text(g, "Rp 12.450.000", 48, 150, 30, Font.BOLD, Color.WHITE);
            text(g, "+12.5% vs last month", 48, 192, 12, Font.PLAIN, Theme.LIME);

            // chart card
            panel(g, 330, 44, 420, 372);
            text(g, "Financial activity", 354, 80, 15, Font.BOLD, Theme.text());
            int[] heights = {120, 170, 140, 205, 175, 245};
            String[] months = {"Jun", "Jul", "Aug", "Sep", "Oct", "Nov"};
            for (int i = 0; i < heights.length; i++) {
                int h = (int) (heights[i] * progress);
                g.setColor(i == 5 ? Theme.LIME : Theme.soft());
                g.fillRoundRect(356 + i * 64, 380 - h, 44, h, 16, 16);
                text(g, months[i], 366 + i * 64, 402, 11, Font.PLAIN, Theme.muted());
            }

            // budget card
            panel(g, 24, 240, 290, 176);
            text(g, "Budget overview", 48, 276, 15, Font.BOLD, Theme.text());
            String[] names = {"Food", "Transport", "Shopping"};
            double[] used = {0.62, 0.40, 0.86};
            for (int i = 0; i < 3; i++) {
                int y = 308 + i * 36;
                text(g, names[i], 48, y, 12, Font.PLAIN, Theme.muted());
                g.setColor(Theme.soft());
                g.fillRoundRect(130, y - 8, 160, 8, 8, 8);
                g.setColor(i == 2 ? Theme.WARNING_FILL : Theme.incomeLine());
                g.fillRoundRect(130, y - 8, (int) (160 * used[i] * progress), 8, 8, 8);
            }

            // ring card
            panel(g, 766, 44, 210, 372);
            text(g, "Savings", 790, 80, 15, Font.BOLD, Theme.text());
            g.setStroke(new java.awt.BasicStroke(16, java.awt.BasicStroke.CAP_ROUND,
                    java.awt.BasicStroke.JOIN_ROUND));
            g.setColor(Theme.soft());
            g.drawOval(806, 118, 130, 130);
            g.setColor(Theme.incomeLine());
            g.drawArc(806, 118, 130, 130, 90, (int) (-250 * progress));
            text(g, Math.round(69 * progress) + "%", 846, 194, 28, Font.BOLD, Theme.text());
            text(g, "Laptop fund", 790, 300, 13, Font.BOLD, Theme.text());
            text(g, "Rp 8.300.000 saved", 790, 322, 12, Font.PLAIN, Theme.muted());

            g.dispose();
        }

        private static void panel(Graphics2D g, int x, int y, int width, int height) {
            g.setColor(Theme.surface());
            g.fillRoundRect(x, y, width, height, 30, 30);
        }

        private static void text(Graphics2D g, String value, int x, int y, float size, int style, Color color) {
            g.setFont(Theme.font(style, size));
            g.setColor(color);
            g.drawString(value, x, y);
        }
    }
}
