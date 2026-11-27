package interfaces;

import model.User;

public interface UserRepository {
    User load();

    void update(User user);
}
