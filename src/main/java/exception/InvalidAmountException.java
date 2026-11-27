package exception;

/** An amount is empty, not a number, zero, negative or too large. */
public class InvalidAmountException extends FinoraException {
    public InvalidAmountException(String message) {
        super(message);
    }
}
