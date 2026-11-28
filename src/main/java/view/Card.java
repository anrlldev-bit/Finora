package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/** The one card surface: rounded, hairline border, optional hover elevation. */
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

    /** Titled card with an optional control in the top right corner. */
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

    /** Lifts the card while the pointer is anywhere inside it. */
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
        // One pixel of inset keeps the outline whole at fractional display scales.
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
            // Soft lime light in one corner, the banking-card signature.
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
}
