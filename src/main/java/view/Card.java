package view;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.awt.Paint;
import java.awt.Point;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RectangularShape;
import java.awt.geom.RoundRectangle2D;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import model.Budget.BudgetStatus;
import model.Category;
import model.Money;
import model.SavingsGoal;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.StandardChartTheme;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.block.BlockBorder;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.RingPlot;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.category.LineAndShapeRenderer;
import org.jfree.chart.renderer.category.StandardBarPainter;
import org.jfree.chart.ui.RectangleEdge;
import org.jfree.chart.ui.RectangleInsets;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.general.DefaultPieDataset;
import service.BudgetService.BudgetProgress;
import service.ReportService.MonthTotal;
import view.Theme.CategoryIcons;
import view.Theme.Icons;
import view.Ui.AnimatedProgress;
import view.Ui.EmptyState;
import view.Ui.IconButton;
import view.Ui.PrimaryButton;

/**
 * Satu-satunya bentuk dasar kartu: sudut membulat, garis tepi tipis, dan efek terangkat opsional
 * saat disorot.
 */
class Card extends JPanel {
    enum Tone { LIGHT, DARK }

    private static final int SHADOW = 4;
    private final Tone tone;
    private boolean raised;

    Card() {
        this(Tone.LIGHT);
    }

    Card(Tone tone) {
        super(new BorderLayout(Theme.MD, Theme.MD));
        this.tone = tone;
        setOpaque(false);
        pad(Theme.LG);
    }

    final void pad(int padding) {
        setBorder(BorderFactory.createEmptyBorder(padding, padding, padding + SHADOW, padding));
    }

    /** Kartu berjudul dengan kontrol opsional di pojok kanan atas. */
    static Card titled(String title, String caption, JComponent corner, JComponent content) {
        Card card = new Card();
        card.add(Ui.row(caption == null ? Ui.heading(title) : Ui.column(Ui.heading(title), Ui.muted(caption)),
                corner == null ? new JPanel(null) {
                    @Override
                    public boolean isOpaque() {
                        return false;
                    }
                } : corner), BorderLayout.NORTH);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    /** Mengangkat kartu selama penunjuk berada di dalamnya. */
    void liftOnHover() {
        MouseAdapter hover = new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                raised = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                Point p = SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), Card.this);
                raised = Card.this.contains(p);
                repaint();
            }
        };
        addMouseListener(hover);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = Icons.smooth(graphics);
        // Jarak satu piksel ke dalam menjaga garis tepi tetap utuh pada skala layar pecahan.
        g.translate(1, 1);
        int w = getWidth() - 3;
        int h = getHeight() - SHADOW - 2;
        int arc = Theme.CARD_RADIUS * 2 - 8;
        for (int i = raised ? SHADOW : 2; i > 0; i--) {
            g.setColor(new Color(0, 0, 0, Theme.isDark() ? 28 : raised ? 12 : 6));
            g.fillRoundRect(0, i, w, h, arc, arc);
        }
        g.setColor(tone == Tone.DARK ? (Theme.isDark() ? Theme.INK_SOFT : Theme.INK) : Theme.surface());
        g.fillRoundRect(0, 0, w, h, arc, arc);
        if (tone == Tone.DARK) {
            // Cahaya lime lembut di salah satu sudut, ciri khas kartu bank.
            g.setClip(new java.awt.geom.RoundRectangle2D.Float(0, 0, w, h, arc, arc));
            g.setPaint(new java.awt.RadialGradientPaint(w, h, Math.max(1, w * 0.75f), new float[]{0f, 1f},
                    new Color[]{new Color(198, 255, 0, 110), new Color(198, 255, 0, 0)}));
            g.fillRect(0, 0, w, h);
            g.setClip(null);
        }
        g.setColor(tone == Tone.DARK && !Theme.isDark() ? Theme.INK : raised ? Theme.NEUTRAL : Theme.border());
        g.drawRoundRect(0, 0, w, h, arc, arc);
        g.dispose();
        super.paintComponent(graphics);
    }

    /** Label, nilai berukuran besar, perbandingan dengan tanda panah, dan ikon kecil. */
    static class SummaryCard extends Card {

        SummaryCard(String title, String value, String icon, JLabel note) {
            this(Tone.LIGHT, title, value, icon, note);
        }

        SummaryCard(Tone tone, String title, String value, String icon, JLabel note) {
            super(tone);
            boolean featured = tone == Tone.DARK;
            Color ink = featured ? Color.WHITE : Theme.text();
            JLabel name = Ui.label(title, Theme.BODY, Font.PLAIN, featured ? new Color(0xBDBDBD) : Theme.muted());
            JLabel badge = new JLabel(Icons.disc(icon, featured ? Theme.LIME : Theme.soft(),
                    featured ? Theme.INK : Theme.text(), 34));
            JLabel amount = Ui.label(value, Theme.DISPLAY - 2, Font.BOLD, ink);
            amount.setToolTipText(value);
            add(Ui.row(name, badge), BorderLayout.NORTH);
            add(Ui.column(amount, note), BorderLayout.SOUTH);
            liftOnHover();
        }

        /** "+12.5% vs last month", diberi warna sesuai baik atau buruknya arah perubahan. */
        static JLabel change(BigDecimal now, BigDecimal before, boolean risingIsGood, boolean onDark) {
            Color quiet = onDark ? new Color(0xBDBDBD) : Theme.muted();
            if (before.signum() == 0) {
                return Ui.label("No data last month", Theme.CAPTION, Font.PLAIN, quiet);
            }
            double percent = Money.percent(now.subtract(before), before.abs());
            boolean good = percent == 0 || (percent > 0) == risingIsGood;
            Color color = onDark ? (good ? Theme.LIME : Theme.EXPENSE_FILL) : good ? Theme.income() : Theme.expense();
            JLabel label = Ui.label(String.format(Locale.US, "%+.1f%% vs last month", percent), Theme.CAPTION,
                    Font.PLAIN, color);
            if (percent != 0) {
                label.setIcon(Icons.line(percent > 0 ? "up" : "down", color, 12));
            }
            return label;
        }
    }

    /** Kartu berisi grafik, dengan kontrol di kanan dan footer opsional. */
    static class FinancialChartCard extends Card {

        FinancialChartCard(String title, String caption, JComponent controls, JComponent chart) {
            add(Ui.row(caption == null ? Ui.heading(title) : Ui.column(Ui.heading(title), Ui.muted(caption)),
                    controls == null ? Ui.inline() : controls), BorderLayout.NORTH);
            add(chart, BorderLayout.CENTER);
        }

        FinancialChartCard footer(JComponent footer) {
            add(footer, BorderLayout.SOUTH);
            return this;
        }
    }

    /** Satu anggaran: kategori, batas, terpakai, sisa, progres, dan status. */
    static class BudgetProgressCard extends Card {

        /** Berikan actions null untuk versi hanya-baca yang dipakai di dashboard. */
        BudgetProgressCard(BudgetProgress p, Function<BigDecimal, String> money, Runnable edit, Runnable delete) {
            BudgetStatus status = p.status();
            JLabel name = Ui.heading(p.budget().getName());
            name.setIcon(p.budget().isOverall() ? Icons.disc("wallet", Theme.INK, Theme.LIME, 34)
                    : CategoryIcons.tile(p.budget().getCategory(), 34));
            name.setIconTextGap(Theme.MD);
            JLabel chip = Ui.label(status.label(), Theme.CAPTION, Font.BOLD, textColor(status));
            add(Ui.row(name, chip), BorderLayout.NORTH);

            BigDecimal remaining = p.remaining();
            JPanel figures = new JPanel(new GridLayout(1, 3, Theme.SM, 0));
            figures.setOpaque(false);
            figures.add(figure("Allocated", money.apply(p.budget().getLimit()), Theme.text()));
            figures.add(figure("Spent", money.apply(p.spent()), Theme.text()));
            figures.add(figure(remaining.signum() < 0 ? "Over by" : "Remaining", money.apply(remaining.abs()),
                    remaining.signum() < 0 ? Theme.expense() : Theme.text()));

            JPanel body = Ui.column(figures);
            Ui.add(body, new AnimatedProgress(p.percent(), fillColor(status)), Theme.MD);
            Ui.add(body, Ui.muted(Math.round(p.percent()) + "% used"), Theme.XS);
            add(body, BorderLayout.CENTER);

            if (edit != null) {
                add(Ui.inline(Ui.button("Edit", edit), Ui.button("Delete", delete)), BorderLayout.SOUTH);
                liftOnHover();
            }
        }

        private static JPanel figure(String label, String value, Color color) {
            JLabel amount = Ui.label(value, Theme.BODY, Font.BOLD, color);
            amount.setToolTipText(value);
            return Ui.column(Ui.muted(label), amount);
        }

        static Color fillColor(BudgetStatus status) {
            return switch (status) {
                case SAFE -> Theme.incomeLine();
                case WARNING -> Theme.WARNING_FILL;
                case EXCEEDED -> Theme.EXPENSE_FILL;
            };
        }

        static Color textColor(BudgetStatus status) {
            return switch (status) {
                case SAFE -> Theme.income();
                case WARNING -> Theme.warning();
                case EXCEEDED -> Theme.expense();
            };
        }
    }

    /** Satu target tabungan beserta progres dan tombol aksinya. */
    static class SavingsGoalCard extends Card {

        SavingsGoalCard(SavingsGoal goal, Function<BigDecimal, String> money, Runnable contribute,
                        Runnable edit, Runnable delete) {
            LocalDate today = LocalDate.now();
            boolean overdue = goal.isOverdue(today);
            long days = ChronoUnit.DAYS.between(today, goal.getDeadline());
            int percent = (int) Math.floor(goal.getProgressPercent());

            JLabel name = Ui.heading(goal.getName());
            name.setIcon(Icons.disc("Savings Goals", Theme.INK, Theme.LIME, 36));
            name.setIconTextGap(Theme.MD);
            add(Ui.row(name, Ui.label(percent + "%", Theme.VALUE, Font.BOLD, Theme.text())), BorderLayout.NORTH);

            JLabel saved = Ui.value(money.apply(goal.getCurrentAmount()));
            JPanel body = Ui.column(
                    Ui.muted(goal.getDescription().isEmpty() ? "No description" : goal.getDescription()));
            Ui.add(body, saved, Theme.MD);
            Ui.add(body, Ui.muted("of " + money.apply(goal.getTargetAmount()) + " target, "
                    + money.apply(goal.getRemainingAmount()) + " to go"), Theme.XS);
            Ui.add(body, new AnimatedProgress(goal.getProgressPercent(), Theme.SAVINGS_FILL), Theme.MD);
            String when = goal.isCompleted() ? "Completed" : overdue ? "Overdue" : days + " days left";
            Color color = overdue ? Theme.expense() : goal.isCompleted() ? Theme.income() : Theme.muted();
            Ui.add(body, Ui.label("Deadline " + goal.getDeadline() + "  ·  " + when, Theme.CAPTION, Font.PLAIN,
                    color), Theme.SM);
            add(body, BorderLayout.CENTER);

            JButton add = new PrimaryButton("Add contribution", contribute);
            add.setEnabled(!goal.isCompleted());
            IconButton editButton = new IconButton("edit", "Edit", edit);
            IconButton deleteButton = new IconButton("trash", "Delete", delete);
            add(Ui.row(Ui.inline(add), Ui.inline(editButton, deleteButton)), BorderLayout.SOUTH);
            liftOnHover();
        }
    }

    /** Panel JFreeChart bertema yang dibuat dari data dari service. */
    final static class Charts {

        private Charts() {
        }

        private static boolean empty(List<MonthTotal> totals) {
            return totals.stream().allMatch(t -> t.income().signum() == 0 && t.expense().signum() == 0);
        }

        private static DefaultCategoryDataset monthly(List<MonthTotal> totals) {
            DefaultCategoryDataset data = new DefaultCategoryDataset();
            for (MonthTotal total : totals) {
                String month = total.month().getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
                data.addValue(total.income(), "Income", month);
                data.addValue(total.expense(), "Expense", month);
            }
            return data;
        }

        /** Garis pemasukan dan pengeluaran; bulan terakhir (yang dipilih) diberi penanda besar. */
        static JComponent activity(List<MonthTotal> totals) {
            if (empty(totals)) {
                return new EmptyState("Financial Reports", "No activity yet", "Add a transaction to see income and expenses.");
            }
            DefaultCategoryDataset data = monthly(totals);
            JFreeChart chart = ChartFactory.createLineChart(null, null, null, data);
            CategoryPlot plot = style(chart);
            LineAndShapeRenderer lines = new LineAndShapeRenderer(true, true) {
                @Override
                public Shape getItemShape(int row, int column) {
                    double d = column == data.getColumnCount() - 1 ? 11 : 6;
                    return new Ellipse2D.Double(-d / 2, -d / 2, d, d);
                }

                @Override
                public Paint getItemFillPaint(int row, int column) {
                    boolean last = column == data.getColumnCount() - 1;
                    return last && row == 0 ? Theme.LIME : last ? Theme.EXPENSE_FILL : Theme.surface();
                }
            };
            lines.setSeriesPaint(0, Theme.incomeLine());
            lines.setSeriesPaint(1, Theme.EXPENSE_FILL);
            for (int i = 0; i < 2; i++) {
                lines.setSeriesStroke(i, new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            }
            lines.setUseFillPaint(true);
            lines.setDrawOutlines(true);
            lines.setUseOutlinePaint(false);
            lines.setDefaultToolTipGenerator((set, row, column) -> set.getRowKey(row) + " "
                    + set.getColumnKey(column) + ": " + number(set.getValue(row, column)));
            plot.setRenderer(lines);
            return panel(chart, 250);
        }

        /** Batang membulat untuk pemasukan dan pengeluaran per bulan. */
        static JComponent comparison(List<MonthTotal> totals) {
            if (empty(totals)) {
                return new EmptyState("Financial Reports", "Nothing to compare", "Add transactions to compare months.");
            }
            JFreeChart chart = ChartFactory.createBarChart(null, null, null, monthly(totals));
            CategoryPlot plot = style(chart);
            BarRenderer bars = rounded(plot);
            bars.setSeriesPaint(0, Theme.incomeLine());
            bars.setSeriesPaint(1, Theme.EXPENSE_FILL);
            return panel(chart, 250);
        }

        /** Total pengeluaran berjalan sepanjang bulan. */
        static JComponent trend(List<Map.Entry<LocalDate, BigDecimal>> points) {
            if (points.stream().allMatch(p -> p.getValue().signum() == 0)) {
                return new EmptyState("Transactions", "No spending this month", "The trend appears after the first expense.");
            }
            DefaultCategoryDataset data = new DefaultCategoryDataset();
            for (Map.Entry<LocalDate, BigDecimal> point : points) {
                data.addValue(point.getValue(), "Spent", Integer.valueOf(point.getKey().getDayOfMonth()));
            }
            JFreeChart chart = ChartFactory.createAreaChart(null, null, null, data);
            CategoryPlot plot = style(chart);
            // Tanpa ini, area grafik menurun ke nol pada hari terakhir.
            ((org.jfree.chart.renderer.category.AreaRenderer) plot.getRenderer())
                    .setEndType(org.jfree.chart.renderer.AreaRendererEndType.LEVEL);
            plot.getRenderer().setSeriesPaint(0, Theme.isDark() ? new Color(198, 255, 0, 90)
                    : new Color(178, 230, 0, 120));
            plot.getDomainAxis().setCategoryMargin(0);
            plot.getDomainAxis().setLowerMargin(0);
            plot.getDomainAxis().setUpperMargin(0);
            // Label setiap lima hari agar sumbu tetap mudah dibaca.
            for (int day = 1; day <= points.size(); day++) {
                if (day != 1 && day % 5 != 0) {
                    plot.getDomainAxis().setTickLabelPaint(Integer.valueOf(day), new Color(0, 0, 0, 0));
                }
            }
            plot.getDomainAxis().setMaximumCategoryLabelWidthRatio(4f);
            chart.removeLegend();
            return panel(chart, 250);
        }

        /** Jumlah tersimpan dibandingkan dengan target untuk setiap tujuan. */
        static JComponent savings(List<SavingsGoal> goals) {
            if (goals.isEmpty()) {
                return new EmptyState("Savings Goals", "No savings goals", "Create a goal to analyse your savings.");
            }
            DefaultCategoryDataset data = new DefaultCategoryDataset();
            for (SavingsGoal goal : goals) {
                data.addValue(goal.getCurrentAmount(), "Saved", goal.getName());
                data.addValue(goal.getTargetAmount(), "Target", goal.getName());
            }
            JFreeChart chart = ChartFactory.createBarChart(null, null, null, data);
            CategoryPlot plot = style(chart);
            BarRenderer bars = rounded(plot);
            bars.setSeriesPaint(0, Theme.SAVINGS_FILL);
            bars.setSeriesPaint(1, Theme.isDark() ? new Color(0x3A3A3A) : new Color(0xDDDDE0));
            bars.setMaximumBarWidth(0.12);
            return panel(chart, 250);
        }

        /** Grafik donat tanpa legenda; pemanggil menampilkan daftar kategori di sebelahnya. */
        static JComponent donut(List<Map.Entry<Category, BigDecimal>> entries, int size) {
            DefaultPieDataset<String> data = new DefaultPieDataset<>();
            entries.forEach(e -> data.setValue(e.getKey().getName(), e.getValue()));
            JFreeChart chart = ChartFactory.createRingChart(null, data, false, true, false);
            chart.setBackgroundPaint(Theme.surface());
            chart.setPadding(RectangleInsets.ZERO_INSETS);
            RingPlot plot = (RingPlot) chart.getPlot();
            plot.setBackgroundPaint(Theme.surface());
            plot.setOutlineVisible(false);
            plot.setShadowPaint(null);
            plot.setSectionDepth(0.28);
            plot.setSeparatorPaint(Theme.surface());
            plot.setSeparatorStroke(new BasicStroke(3f));
            plot.setSeparatorsVisible(true);
            plot.setSectionOutlinesVisible(false);
            plot.setLabelGenerator(null);
            plot.setToolTipGenerator((set, key) -> key + ": " + number(set.getValue(key)));
            entries.forEach(e -> plot.setSectionPaint(e.getKey().getName(), Color.decode(e.getKey().getColor())));
            ChartPanel panel = panel(chart, size);
            panel.setPreferredSize(new Dimension(size, size));
            return panel;
        }

        private static String number(Number value) {
            return new DecimalFormat("#,##0.##").format(value);
        }

        private static CategoryPlot style(JFreeChart chart) {
            StandardChartTheme.createLegacyTheme().apply(chart);
            Font font = Theme.font(Font.PLAIN, 11);
            chart.setBackgroundPaint(Theme.surface());
            chart.setPadding(RectangleInsets.ZERO_INSETS);
            CategoryPlot plot = chart.getCategoryPlot();
            plot.setBackgroundPaint(Theme.surface());
            plot.setOutlineVisible(false);
            plot.setInsets(new RectangleInsets(4, 0, 0, 4));
            plot.setAxisOffset(RectangleInsets.ZERO_INSETS);
            plot.setRangeGridlinePaint(Theme.border());
            plot.setRangeGridlineStroke(new BasicStroke(1f));
            plot.getDomainAxis().setTickLabelPaint(Theme.muted());
            plot.getDomainAxis().setTickLabelFont(font);
            plot.getDomainAxis().setAxisLineVisible(false);
            plot.getDomainAxis().setTickMarksVisible(false);
            NumberAxis axis = (NumberAxis) plot.getRangeAxis();
            axis.setTickLabelPaint(Theme.muted());
            axis.setTickLabelFont(font);
            axis.setAxisLineVisible(false);
            axis.setTickMarksVisible(false);
            NumberFormat compact = NumberFormat.getCompactNumberInstance(Locale.US, NumberFormat.Style.SHORT);
            compact.setMaximumFractionDigits(1);
            axis.setNumberFormatOverride(compact);
            if (chart.getLegend() != null) {
                chart.getLegend().setBackgroundPaint(Theme.surface());
                chart.getLegend().setItemPaint(Theme.muted());
                chart.getLegend().setItemFont(font);
                chart.getLegend().setFrame(BlockBorder.NONE);
            }
            return plot;
        }

        private static BarRenderer rounded(CategoryPlot plot) {
            BarRenderer bars = (BarRenderer) plot.getRenderer();
            bars.setShadowVisible(false);
            bars.setItemMargin(0.08);
            plot.getDomainAxis().setCategoryMargin(0.35);
            bars.setBarPainter(new StandardBarPainter() {
                @Override
                public void paintBar(Graphics2D g, BarRenderer renderer, int row, int column,
                                     RectangularShape bar, RectangleEdge base) {
                    g.setPaint(renderer.getItemPaint(row, column));
                    double arc = Math.min(10, bar.getWidth());
                    g.fill(new RoundRectangle2D.Double(bar.getX(), bar.getY(), bar.getWidth(), bar.getHeight(),
                            arc, arc));
                }
            });
            bars.setDefaultToolTipGenerator((set, row, column) -> set.getRowKey(row) + " "
                    + set.getColumnKey(column) + ": " + number(set.getValue(row, column)));
            return bars;
        }

        private static ChartPanel panel(JFreeChart chart, int height) {
            ChartPanel panel = new ChartPanel(chart);
            panel.setPreferredSize(new Dimension(320, height));
            panel.setMinimumDrawWidth(0);
            panel.setMinimumDrawHeight(0);
            panel.setMaximumDrawWidth(4000);
            panel.setMaximumDrawHeight(2000);
            panel.setPopupMenu(null);
            panel.setMouseZoomable(false);
            panel.setOpaque(false);
            return panel;
        }
    }
}
