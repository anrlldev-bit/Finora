package exception;

/** Saving an expense would push a budget over its limit; the user may confirm and retry. */
public class BudgetExceededException extends FinoraException {
    public BudgetExceededException(String message) {
        super(message);
    }
}
