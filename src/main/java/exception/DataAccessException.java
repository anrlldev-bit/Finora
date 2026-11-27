package exception;

/** The database could not be opened, read or written. */
public class DataAccessException extends FinoraException {
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
