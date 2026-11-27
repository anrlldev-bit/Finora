package exception;

/** Invalid input that is not an amount or a transaction field. */
public class ValidationException extends FinoraException {
    public ValidationException(String message) {
        super(message);
    }
}
