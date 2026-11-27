package exception;

/** A transaction has a missing or inconsistent field. */
public class InvalidTransactionException extends FinoraException {
    public InvalidTransactionException(String message) {
        super(message);
    }
}
