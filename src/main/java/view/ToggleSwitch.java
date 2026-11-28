package view;

import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.Icon;
import javax.swing.JCheckBox;

/** A check box drawn as an on/off switch. */
class ToggleSwitch extends JCheckBox {
    ToggleSwitch(String text) {
        super(text);
        setOpaque(false);
        setIconTextGap(Theme.MD);
        setIcon(new Track(false));
        setSelectedIcon(new Track(true));
    }

    private final class Track implements Icon {
        private final boolean on;

        Track(boolean on) {
            this.on = on;
        }

        @Override
        public void paintIcon(Component c, Graphics graphics, int x, int y) {
            Graphics2D g = Icons.smooth(graphics);
            g.setColor(on ? Theme.LIME : Theme.isDark() ? Theme.INK_SOFT : new java.awt.Color(0xDCDCE0));
            g.fillRoundRect(x, y, 40, 22, 22, 22);
            g.setColor(on ? Theme.INK : java.awt.Color.WHITE);
            g.fillOval(x + (on ? 21 : 3), y + 3, 16, 16);
            if (isFocusOwner()) {
                g.setColor(Theme.NEUTRAL);
                g.drawRoundRect(x, y, 39, 21, 22, 22);
            }
            g.dispose();
        }

        @Override
        public int getIconWidth() {
            return 40;
        }

        @Override
        public int getIconHeight() {
            return 22;
        }
    }
}
