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
 * Pintu masuk berkata sandi untuk satu akun lokal. Yang disimpan hanya hash PBKDF2 beserta salt.
 * Ini membatasi akses lewat aplikasi, tetapi tidak mengenkripsi file database.
 */
public class AuthService {
    private static final int ITERATIONS = 120_000;
    private static final int MINIMUM_LENGTH = 6;

    private final UserRepository users;

    public AuthService(UserRepository users) {
        this.users = users;
    }

    /** Bernilai true jika kata sandi sudah pernah dibuat. */
    public boolean hasAccount() {
        return users.credentials().isPresent();
    }

    /** Membuat kata sandi untuk pertama kali; catatan yang sudah ada tetap disimpan. */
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

    /** Menghitung ulang hash dari input lalu membandingkannya dengan hash tersimpan. */
    public void login(char[] password) {
        if (password == null || password.length == 0) {
            throw new ValidationException("Enter your password.");
        }
        String[] stored = users.credentials()
                .orElseThrow(() -> new ValidationException("Create an account first."));
        byte[] salt = Base64.getDecoder().decode(stored[1]);
        // Perbandingan dengan waktu konstan.
        if (!MessageDigest.isEqual(Base64.getDecoder().decode(stored[0]), hash(password, salt))) {
            throw new ValidationException("Wrong password.");
        }
    }

    /** Kata sandi lama harus benar sebelum diganti. */
    public void changePassword(char[] current, char[] next, char[] confirmation) {
        login(current);
        requireStrong(next, confirmation);
        store(next);
    }

    /** Syarat kata sandi: minimal 6 karakter dan konfirmasinya sama. */
    private static void requireStrong(char[] password, char[] confirmation) {
        if (password == null || password.length < MINIMUM_LENGTH) {
            throw new ValidationException("Password needs at least " + MINIMUM_LENGTH + " characters.");
        }
        if (!java.util.Arrays.equals(password, confirmation)) {
            throw new ValidationException("The two passwords do not match.");
        }
    }

    /** Membuat salt acak baru lalu menyimpan hash beserta salt-nya. */
    private void store(char[] password) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        users.saveCredentials(Base64.getEncoder().encodeToString(hash(password, salt)),
                Base64.getEncoder().encodeToString(salt));
    }

    /** Hash PBKDF2 sengaja dibuat lambat agar sulit ditebak. */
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
