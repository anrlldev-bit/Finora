package exception;

/** Database tidak dapat dibuka, dibaca, atau ditulis. */
public class DataAccessException extends FinoraException {
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
