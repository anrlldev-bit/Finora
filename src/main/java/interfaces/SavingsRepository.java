package interfaces;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import model.SavingsGoal;

/** Kontrak penyimpanan target tabungan beserta setorannya. */
public interface SavingsRepository {
    /**
     * Menyimpan target beserta setoran pertamanya (jika lebih dari nol) dalam satu transaksi
     * database.
     */
    SavingsGoal save(SavingsGoal goal, BigDecimal initialAmount, LocalDate date);

    void update(SavingsGoal goal);

    void delete(int id);

    List<SavingsGoal> findAll();

    void addContribution(int goalId, BigDecimal amount, LocalDate date);

    BigDecimal totalSaved();

    /** Jumlah setoran yang dilakukan pada atau sebelum tanggal tersebut. */
    BigDecimal totalSavedUpTo(LocalDate date);
}
