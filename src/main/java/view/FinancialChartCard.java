package view;

import java.awt.BorderLayout;
import javax.swing.JComponent;

/** Card holding a chart, with controls on the right and an optional footer. */
class FinancialChartCard extends Card {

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
