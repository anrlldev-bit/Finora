package exception;

/** A record with the same unique value already exists. */
public class DuplicateDataException extends FinoraException {
    public DuplicateDataException(String message) {
        super(message);
    }
}
