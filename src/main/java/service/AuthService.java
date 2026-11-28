package service;

import exception.ValidationException;
import interfaces.UserRepository;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import model.User;

/**
 * Password gate for the single local account. Only a salted PBKDF2 hash is stored.
 * It controls access through the application; it does not encrypt the database file.
 */
public class AuthService {
    private static final int ITERATIONS = 120_000;
    private static final int MINIMUM_LENGTH = 6;

    private final UserRepository users;

    public AuthService(UserRepository users) {
        this.users = users;
    }

    public boolean hasAccount() {
        return users.credentials().isPresent();
    }

    /** Creates the password the first time; existing records are kept. */
    public void register(String name, char[] password, char[] confirmation) {
        if (hasAccount()) {
            throw new ValidationException("An account already exists on this computer.");
        }
        User user = users.load();
        user.setName(name);
        requireStrong(password, confirmation);
        users.update(user);
        store(password);
    }

    public void login(char[] password) {
        if (password == null || password.length == 0) {
            throw new ValidationException("Enter your password.");
        }
        String[] stored = users.credentials()
                .orElseThrow(() -> new ValidationException("Create an account first."));
        byte[] salt = Base64.getDecoder().decode(stored[1]);
        // Constant-time comparison.
        if (!MessageDigest.isEqual(Base64.getDecoder().decode(stored[0]), hash(password, salt))) {
            throw new ValidationException("Wrong password.");
        }
    }

    public void changePassword(char[] current, char[] next, char[] confirmation) {
        login(current);
        requireStrong(next, confirmation);
        store(next);
    }

    private static void requireStrong(char[] password, char[] confirmation) {
        if (password == null || password.length < MINIMUM_LENGTH) {
            throw new ValidationException("Password needs at least " + MINIMUM_LENGTH + " characters.");
        }
        if (!java.util.Arrays.equals(password, confirmation)) {
            throw new ValidationException("The two passwords do not match.");
        }
    }

    private void store(char[] password) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        users.saveCredentials(Base64.getEncoder().encodeToString(hash(password, salt)),
                Base64.getEncoder().encodeToString(salt));
    }

    private static byte[] hash(char[] password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2 is not available in this Java runtime", e);
        } finally {
            spec.clearPassword();
        }
    }
}
