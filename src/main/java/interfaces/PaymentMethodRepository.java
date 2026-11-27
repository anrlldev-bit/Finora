package interfaces;

import java.util.List;
import model.PaymentMethod;

public interface PaymentMethodRepository {
    PaymentMethod save(PaymentMethod method);

    void update(PaymentMethod method);

    void delete(int id);

    List<PaymentMethod> findAll();

    int countTransactions(int methodId);
}
