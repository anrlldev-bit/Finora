package view;

import javax.swing.JButton;

/** The lime call-to-action pill. */
class PrimaryButton extends JButton {
    PrimaryButton(String text, Runnable action) {
        super(text);
        setName(text);
        setFont(Theme.font(java.awt.Font.BOLD, Theme.BODY));
        putClientProperty("FlatLaf.style", "background: #C6FF00; foreground: #111111;"
                + "hoverBackground: #B4EB00; pressedBackground: #A2D400; borderWidth: 0;"
                + "focusWidth: 1; margin: 9,18,9,18");
        addActionListener(e -> Ui.run(this, action));
    }
}
