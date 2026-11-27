package view;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.JComponent;
import javax.swing.Timer;

/** Rounded progress bar that fills from zero when first shown. */
class AnimatedProgress extends JComponent {
    private static final int MILLIS = 450;
    private final double percent;
    private final Color fill;
    private final Color track;
    private Timer timer;
    private long start;
    private double shown;

    AnimatedProgress(double percent, Color fill) {
        this(percent, fill, Theme.soft());
    }

    AnimatedProgress(double percent, Color fill, Color track) {
        this.percent = Math.max(0, Math.min(100, percent));
        this.fill = fill;
        this.track = track;
        setPreferredSize(new Dimension(80, 8));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 8));
        setToolTipText(Math.round(this.percent) + "% progress");
    }

    @Override
    public void addNotify() {
        super.addNotify();
        start = System.currentTimeMillis();
        timer = new Timer(16, e -> {
            double t = Math.min(1, (System.currentTimeMillis() - start) / (double) MILLIS);
            shown = percent * (1 - Math.pow(1 - t, 3));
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
        int h = 8;
        int y = (getHeight() - h) / 2;
        g.setColor(track);
        g.fillRoundRect(0, y, getWidth(), h, h, h);
        if (shown > 0) {
            g.setColor(fill);
            g.fillRoundRect(0, y, Math.max(h, (int) Math.round(getWidth() * shown / 100)), h, h, h);
        }
        g.dispose();
    }
}
