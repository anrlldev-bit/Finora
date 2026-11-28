package view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RectangularShape;
import java.awt.geom.RoundRectangle2D;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.swing.JComponent;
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
import model.Category;
import model.SavingsGoal;
import service.ReportService.MonthTotal;

/** Themed JFreeChart panels built from data supplied by the services. */
final class Charts {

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

    /** Income and expense lines; the last (selected) month carries a large marker. */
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

    /** Rounded income and expense bars per month. */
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

    /** Running total of spending through the month. */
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
        // Without this the area slopes down to zero on the last day.
        ((org.jfree.chart.renderer.category.AreaRenderer) plot.getRenderer())
                .setEndType(org.jfree.chart.renderer.AreaRendererEndType.LEVEL);
        plot.getRenderer().setSeriesPaint(0, Theme.isDark() ? new Color(198, 255, 0, 90)
                : new Color(178, 230, 0, 120));
        plot.getDomainAxis().setCategoryMargin(0);
        plot.getDomainAxis().setLowerMargin(0);
        plot.getDomainAxis().setUpperMargin(0);
        // Label every fifth day so the axis stays readable.
        for (int day = 1; day <= points.size(); day++) {
            if (day != 1 && day % 5 != 0) {
                plot.getDomainAxis().setTickLabelPaint(Integer.valueOf(day), new Color(0, 0, 0, 0));
            }
        }
        plot.getDomainAxis().setMaximumCategoryLabelWidthRatio(4f);
        chart.removeLegend();
        return panel(chart, 250);
    }

    /** Saved against target for each goal. */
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

    /** Donut without a legend; the caller lists categories next to it. */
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
