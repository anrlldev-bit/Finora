package service;

import exception.ValidationException;
import interfaces.PaymentMethodRepository;
import interfaces.UserRepository;
import java.util.List;
import model.Money.Currency;
import model.PaymentMethod;
import model.User;

/** Preferensi pengguna dan metode pembayaran. */
public class SettingsService {
    private final UserRepository users;
    private final PaymentMethodRepository methods;

    public SettingsService(UserRepository users, PaymentMethodRepository methods) {
        this.users = users;
        this.methods = methods;
    }

    public User user() {
        return users.load();
    }

    /** Menyimpan semua preferensi pengguna sekaligus. */
    public void savePreferences(String name, Currency currency, boolean darkMode, int warningThreshold,
                                boolean confirmOverBudget) {
        User user = users.load();
        user.setName(name);
        user.setCurrency(currency);
        user.setDarkMode(darkMode);
        user.setWarningThreshold(warningThreshold);
        user.setConfirmOverBudget(confirmOverBudget);
        users.update(user);
    }

    /** Membalik tema terang dan gelap, lalu menyimpannya. */
    public void toggleDarkMode() {
        User user = users.load();
        user.setDarkMode(!user.isDarkMode());
        users.update(user);
    }

    public List<PaymentMethod> paymentMethods() {
        return methods.findAll();
    }

    public void savePaymentMethod(int id, String name) {
        PaymentMethod method = new PaymentMethod(id, name);
        if (id == 0) {
            methods.save(method);
        } else {
            methods.update(method);
        }
    }

    /** Metode yang sudah dipakai, atau satu-satunya, tidak boleh dihapus. */
    public void deletePaymentMethod(PaymentMethod method) {
        if (methods.countTransactions(method.getId()) > 0) {
            throw new ValidationException("\"" + method.getName()
                    + "\" is used by transactions and cannot be deleted. You can rename it instead.");
        }
        if (methods.findAll().size() <= 1) {
            throw new ValidationException("At least one payment method is required.");
        }
        methods.delete(method.getId());
    }
}
