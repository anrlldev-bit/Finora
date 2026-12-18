package app;

import exception.DataAccessException;
import exception.ValidationException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Akun-akun di komputer ini. Setiap akun memiliki file database sendiri, sehingga catatan seseorang
 * tidak pernah tercampur dengan milik orang lain. Akun pertama memakai file utama (catatan yang
 * dibuat sebelum ada fitur akun tetap tersimpan); akun berikutnya dibuat di folder "accounts" di
 * sebelahnya.
 */
public class Accounts implements AutoCloseable {
    private final Path primary;
    private final Path folder;
    private AppContext current;

    public Accounts(Path primary) {
        this.primary = primary.toAbsolutePath();
        this.folder = this.primary.resolveSibling("accounts");
        current = new AppContext(this.primary);
    }

    /** Akun yang sedang masuk, atau akun utama sebelum ada yang masuk. */
    public AppContext current() {
        return current;
    }

    /** Bernilai true jika sudah ada minimal satu akun di komputer ini. */
    public boolean any() {
        return files().stream().anyMatch(file -> nameOf(file) != null);
    }

    /** Mencari akun dengan nama tersebut lalu memeriksa kata sandinya. */
    public AppContext login(String name, char[] password) {
        if (name == null || name.isBlank()) {
            throw new ValidationException("Enter your name.");
        }
        if (password == null || password.length == 0) {
            throw new ValidationException("Enter your password.");
        }
        for (Path file : files()) {
            if (!name.trim().equalsIgnoreCase(nameOf(file))) {
                continue;
            }
            AppContext context = new AppContext(file);
            try {
                context.auth().login(password);
                return use(context);
            } catch (ValidationException wrongPassword) {
                context.close();
            }
        }
        // Pesan yang sama untuk kedua kasus, agar tidak diketahui nama mana yang terdaftar.
        throw new ValidationException("Wrong name or password.");
    }

    /** Membuat akun baru; jika gagal, file database yang belum selesai dihapus kembali. */
    public AppContext register(String name, char[] password, char[] confirmation) {
        String wanted = name == null ? "" : name.trim();
        if (files().stream().anyMatch(file -> wanted.equalsIgnoreCase(nameOf(file)))) {
            throw new ValidationException("That name already has an account. Log in instead.");
        }
        boolean first = nameOf(primary) == null;
        Path file = first ? primary : freeFile();
        AppContext context = new AppContext(file);
        try {
            context.auth().register(wanted, password, confirmation);
        } catch (RuntimeException e) {
            context.close();
            if (!first) {
                discard(file); // baru saja dibuat oleh pemanggilan ini dan masih kosong
            }
            throw e;
        }
        return use(context);
    }

    /** Nama akun yang tersimpan di file, atau null jika file belum memiliki akun. */
    private String nameOf(Path file) {
        try (AppContext context = new AppContext(file)) {
            return context.auth().hasAccount() ? context.settings().user().getName() : null;
        } catch (DataAccessException unreadable) {
            return null;
        }
    }

    /** Semua file database akun: file utama ditambah isi folder "accounts". */
    private List<Path> files() {
        List<Path> files = new ArrayList<>();
        files.add(primary);
        if (Files.isDirectory(folder)) {
            try (Stream<Path> found = Files.list(folder)) {
                found.filter(p -> p.toString().endsWith(".db")).sorted().forEach(files::add);
            } catch (IOException e) {
                throw new DataAccessException("Could not read the accounts folder.", e);
            }
        }
        return files;
    }

    /** Nama file akun berikutnya yang belum dipakai. */
    private Path freeFile() {
        int number = 2;
        while (Files.exists(folder.resolve("account-" + number + ".db"))) {
            number++;
        }
        return folder.resolve("account-" + number + ".db");
    }

    private static void discard(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            throw new DataAccessException("Could not remove the unfinished account file.", e);
        }
    }

    /** Menutup akun sebelumnya lalu menjadikan akun ini sebagai akun aktif. */
    private AppContext use(AppContext context) {
        current.close();
        current = context;
        return context;
    }

    @Override
    public void close() {
        current.close();
    }
}
