package view;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Centred icon, headline and hint for places with no data yet. */
class EmptyState extends JPanel {
    EmptyState(String headline, String hint) {
        this("wallet", headline, hint);
    }

    EmptyState(String icon, String headline, String hint) {
        super(new GridBagLayout());
        setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.insets = new Insets(Theme.XS, 0, Theme.XS, 0);
        add(new JLabel(Icons.disc(icon, Theme.soft(), Theme.muted(), 52)), c);
        add(Ui.heading(headline), c);
        add(Ui.muted(hint), c);
        setPreferredSize(new java.awt.Dimension(260, 160));
    }
}
