package view;

import app.AppContext;
import java.awt.BorderLayout;
import java.math.BigDecimal;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/** A screen: scrollable content that can reload itself from the services. */
abstract class BasePanel extends JPanel {
    protected final AppContext app;
    protected final Ui.Page page = new Ui.Page();

    BasePanel(AppContext app) {
        super(new BorderLayout());
        this.app = app;
        setBackground(Theme.background());
        JScrollPane scroll = new JScrollPane(page);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getViewport().setBackground(Theme.background());
        add(scroll, BorderLayout.CENTER);
    }

    /** Reloads everything shown from the database. */
    abstract void refresh();

    protected String money(BigDecimal value) {
        return app.settings().user().getCurrency().format(value);
    }

    protected static void replace(JPanel holder, java.awt.Component content) {
        holder.removeAll();
        holder.add(content);
        holder.revalidate();
        holder.repaint();
    }
}
