package app;

import exception.DataAccessException;
import exception.DuplicateDataException;
import exception.ValidationException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Accounts on this computer. Each account is its own database file, so one
 * person's records are never mixed with another's. The first account uses the
 * main file (keeping any records made before accounts existed); later ones are
 * created in an "accounts" folder next to it.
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

    /** The signed-in account, or the main one before anyone signs in. */
    public AppContext current() {
        return current;
    }

    public boolean any() {
        return files().stream().anyMatch(file -> nameOf(file) != null);
    }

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
        // One message for both cases, so it does not reveal which names exist.
        throw new ValidationException("Wrong name or password.");
    }

    public AppContext register(String name, char[] password, char[] confirmation) {
        String wanted = name == null ? "" : name.trim();
        if (files().stream().anyMatch(file -> wanted.equalsIgnoreCase(nameOf(file)))) {
            throw new DuplicateDataException("That name already has an account. Log in instead.");
        }
        boolean first = nameOf(primary) == null;
        Path file = first ? primary : freeFile();
        AppContext context = new AppContext(file);
        try {
            context.auth().register(wanted, password, confirmation);
        } catch (RuntimeException e) {
            context.close();
            if (!first) {
                discard(file); // created by this call a moment ago, and still empty
            }
            throw e;
        }
        return use(context);
    }

    /** Name of the account stored in the file, or null when it has none. */
    private String nameOf(Path file) {
        try (AppContext context = new AppContext(file)) {
            return context.auth().hasAccount() ? context.settings().user().getName() : null;
        } catch (DataAccessException unreadable) {
            return null;
        }
    }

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
