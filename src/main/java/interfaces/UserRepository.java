package interfaces;

import java.util.Optional;
import model.User;

public interface UserRepository {
    User load();

    void update(User user);

    /** Password hash and salt, when a password has been set. */
    Optional<String[]> credentials();

    void saveCredentials(String hash, String salt);
}
