package exception;

/** A category cannot be deleted while transactions still reference it. */
public class CategoryInUseException extends FinoraException {
    public CategoryInUseException(String message) {
        super(message);
    }
}
