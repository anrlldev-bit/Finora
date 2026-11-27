package exception;

/** Base class of every application error. Its message is safe to show to the user. */
public class FinoraException extends RuntimeException {
    public FinoraException(String message) {
        super(message);
    }

    public FinoraException(String message, Throwable cause) {
        super(message, cause);
    }
}
