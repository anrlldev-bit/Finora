package app;

import java.nio.file.Path;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import view.MainFrame;
import view.Theme;

public final class Main {

    private Main() {
    }

    /**
     * Titik awal aplikasi: menentukan database, menangani error tak terduga, lalu membuka jendela.
     */
    public static void main(String[] args) {
        // -Dfinora.db=<file> mengarahkan aplikasi ke database lain (dipakai untuk demo dan
        // pengujian).
        Path file = Path.of(System.getProperty("finora.db",
                Path.of(System.getProperty("user.home"), ".finora", "finora.db").toString()));
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            error.printStackTrace();
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null,
                    "Something went wrong: " + error.getMessage(), "Finora", JOptionPane.ERROR_MESSAGE));
        });
        SwingUtilities.invokeLater(() -> {
            try {
                Accounts accounts = new Accounts(file);
                Runtime.getRuntime().addShutdownHook(new Thread(accounts::close));
                Theme.apply(accounts.current().settings().user().isDarkMode());
                new MainFrame(accounts).setVisible(true);
            } catch (RuntimeException e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null, e.getMessage(), "Finora could not start",
                        JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
        });
    }
}
