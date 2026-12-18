package interfaces;

import java.util.List;
import model.PaymentMethod;

/** Kontrak penyimpanan metode pembayaran. */
public interface PaymentMethodRepository {
    PaymentMethod save(PaymentMethod method);

    void update(PaymentMethod method);

    void delete(int id);

    List<PaymentMethod> findAll();

    /** Jumlah transaksi yang memakai metode pembayaran tersebut. */
    int countTransactions(int methodId);
}
