package exception;

// Menyimpan pengeluaran ini akan melewati batas anggaran. Pengguna boleh mengonfirmasi lalu mencoba
// lagi.
public class BudgetExceededException extends FinoraException {
    public BudgetExceededException(String message) {
        super(message);
    }
}
