package exception;

/** Induk dari semua error aplikasi. Pesannya aman untuk ditampilkan kepada pengguna. */
public class FinoraException extends RuntimeException {
    public FinoraException(String message) {
        super(message);
    }

    public FinoraException(String message, Throwable cause) {
        super(message, cause);
    }
}
