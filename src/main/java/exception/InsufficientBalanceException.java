package exception;

/** A savings contribution is larger than the money available. */
public class InsufficientBalanceException extends FinoraException {
    public InsufficientBalanceException(String message) {
        super(message);
    }
}
