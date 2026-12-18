package exception;

/** Input tidak valid, misalnya jumlah, data transaksi, nama, atau kata sandi. */
public class ValidationException extends FinoraException {
    public ValidationException(String message) {
        super(message);
    }
}
