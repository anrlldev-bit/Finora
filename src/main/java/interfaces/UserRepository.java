package interfaces;

import java.util.Optional;
import model.User;

public interface UserRepository {
    User load();

    void update(User user);

    /** Hash dan salt kata sandi, jika kata sandi sudah dibuat. */
    Optional<String[]> credentials();

    void saveCredentials(String hash, String salt);
}
