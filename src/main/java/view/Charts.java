package view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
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
import org.jfree.chart.labels.StandardPieSectionLabelGenerator;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.RingPlot;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.category.StandardBarPainter;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.general.DefaultPieDataset;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;
import model.Category;
import service.ReportService.MonthTotal;

/** Builds themed JFreeChart panels from data supplied by the services. */
final class Charts {

    private Charts() {
    }

    static JComponent incomeVsExpense(List<MonthTotal> totals) {
        if (totals.stream().allMatch(t -> t.income().signum() == 0 && t.expense().signum() == 0)) {
            return Ui.emptyState("No data to chart", "Add transactions to compare income and expenses.");
        }
        DefaultCategoryDataset data = new DefaultCategoryDataset();
        for (MonthTotal total : totals) {
            String month = total.month().getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
            data.addValue(total.income(), "Income", month);
            data.addValue(total.expense(), "Expense", month);
        }
        JFreeChart chart = ChartFactory.createBarChart(null, null, null, data);
        CategoryPlot plot = style(chart, chart.getCategoryPlot());
        BarRenderer bars = (BarRenderer) plot.getRenderer();
        bars.setBarPainter(new StandardBarPainter());
        bars.setShadowVisible(false);
        bars.setItemMargin(0.05);
        bars.setSeriesPaint(0, Theme.income());
        bars.setSeriesPaint(1, Theme.expense());
        return panel(chart);
    }

    static JComponent spendingTrend(List<Map.Entry<LocalDate, BigDecimal>> points) {
        if (points.stream().allMatch(p -> p.getValue().signum() == 0)) {
            return Ui.emptyState("No spending this month", "The trend appears after the first expense.");
        }
        XYSeries series = new XYSeries("Total spent");
        for (Map.Entry<LocalDate, BigDecimal> point : points) {
            series.add(point.getKey().getDayOfMonth(), point.getValue());
        }
        JFreeChart chart = ChartFactory.createXYLineChart(null, "Day of month", null,
                new XYSeriesCollection(series));
        StandardChartTheme.createLegacyTheme().apply(chart);
        chart.setBackgroundPaint(Theme.surface());
        XYPlot plot = chart.getXYPlot();
        plot.setBackgroundPaint(Theme.surface());
        plot.setOutlineVisible(false);
        plot.setRangeGridlinePaint(Theme.border());
        plot.setDomainGridlinesVisible(false);
        NumberAxis days = (NumberAxis) plot.getDomainAxis();
        days.setStandardTickUnits(NumberAxis.createIntegerTickUnits());
        days.setRange(1, points.size());
        styleAxis(days);
        styleAxis((NumberAxis) plot.getRangeAxis());
        ((NumberAxis) plot.getRangeAxis()).setNumberFormatOverride(compact());
        plot.getRenderer().setSeriesPaint(0, Theme.expense());
        plot.getRenderer().setSeriesStroke(0, new BasicStroke(2.5f));
        styleLegend(chart);
        return panel(chart);
    }

    private static void styleAxis(NumberAxis axis) {
        Font font = new Font("Segoe UI", Font.PLAIN, 11);
        axis.setTickLabelPaint(Theme.muted());
        axis.setTickLabelFont(font);
        axis.setLabelPaint(Theme.muted());
        axis.setLabelFont(font);
    }

    private static NumberFormat compact() {
        NumberFormat format = NumberFormat.getCompactNumberInstance(Locale.US, NumberFormat.Style.SHORT);
        format.setMaximumFractionDigits(1);
        return format;
    }

    static JComponent expenseDistribution(List<Map.Entry<Category, BigDecimal>> entries) {
        if (entries.isEmpty()) {
            return Ui.emptyState("No expenses in this period", "The distribution appears here.");
        }
        DefaultPieDataset<String> data = new DefaultPieDataset<>();
        for (Map.Entry<Category, BigDecimal> entry : entries) {
            data.setValue(entry.getKey().getName(), entry.getValue());
        }
        JFreeChart chart = ChartFactory.createRingChart(null, data, true, true, false);
        chart.setBackgroundPaint(Theme.surface());
        RingPlot plot = (RingPlot) chart.getPlot();
        plot.setBackgroundPaint(Theme.surface());
        plot.setOutlineVisible(false);
        plot.setShadowPaint(null);
        plot.setSectionDepth(0.34);
        plot.setSeparatorsVisible(false);
        plot.setLabelGenerator(null);
        plot.setToolTipGenerator((dataset, key) -> key + ": "
                + new DecimalFormat("#,##0.##").format(dataset.getValue(key)));
        plot.setLegendLabelGenerator(new StandardPieSectionLabelGenerator(
                "{0}  {2}", NumberFormat.getNumberInstance(), NumberFormat.getPercentInstance()));
        for (Map.Entry<Category, BigDecimal> entry : entries) {
            plot.setSectionPaint(entry.getKey().getName(), Color.decode(entry.getKey().getColor()));
        }
        styleLegend(chart);
        return panel(chart);
    }

    private static CategoryPlot style(JFreeChart chart, CategoryPlot plot) {
        StandardChartTheme.createLegacyTheme().apply(chart);
        chart.setBackgroundPaint(Theme.surface());
        plot.setBackgroundPaint(Theme.surface());
        plot.setOutlineVisible(false);
        plot.setRangeGridlinePaint(Theme.border());
        Font font = new Font("Segoe UI", Font.PLAIN, 11);
        plot.getDomainAxis().setTickLabelPaint(Theme.muted());
        plot.getDomainAxis().setTickLabelFont(font);
        plot.getDomainAxis().setLabelPaint(Theme.muted());
        plot.getDomainAxis().setLabelFont(font);
        NumberAxis axis = (NumberAxis) plot.getRangeAxis();
        styleAxis(axis);
        axis.setNumberFormatOverride(compact());
        styleLegend(chart);
        return plot;
    }

    private static void styleLegend(JFreeChart chart) {
        if (chart.getLegend() != null) {
            chart.getLegend().setBackgroundPaint(Theme.surface());
            chart.getLegend().setItemPaint(Theme.text());
            chart.getLegend().setItemFont(new Font("Segoe UI", Font.PLAIN, 11));
            chart.getLegend().setFrame(org.jfree.chart.block.BlockBorder.NONE);
        }
    }

    private static ChartPanel panel(JFreeChart chart) {
        ChartPanel panel = new ChartPanel(chart);
        panel.setPreferredSize(new Dimension(360, 260));
        panel.setMinimumDrawWidth(0);
        panel.setMinimumDrawHeight(0);
        panel.setMaximumDrawWidth(4000);
        panel.setMaximumDrawHeight(2000);
        panel.setPopupMenu(null);
        panel.setMouseZoomable(false);
        return panel;
    }
}
