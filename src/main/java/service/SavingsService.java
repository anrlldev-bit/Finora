package service;

import exception.ValidationException;
import interfaces.SavingsRepository;
import interfaces.TransactionRepository;
import interfaces.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import model.SavingsGoal;
import model.Transaction.TransactionFilter;
import model.Wallet;
import service.TransactionService.InputParser;

/** Target tabungan. Uang yang ditabung disisihkan dari total saldo. */
public class SavingsService {
    private final SavingsRepository savings;
    private final TransactionRepository transactions;
    private final UserRepository users;

    public SavingsService(SavingsRepository savings, TransactionRepository transactions,
                          UserRepository users) {
        this.savings = savings;
        this.transactions = transactions;
        this.users = users;
    }

    public List<SavingsGoal> findAll() {
        return savings.findAll();
    }

    public BigDecimal totalSaved() {
        return savings.totalSaved();
    }

    /** Saldo yang belum disisihkan untuk target mana pun. */
    public BigDecimal availableBalance() {
        return new Wallet(transactions.find(TransactionFilter.all())).calculateBalance()
                .subtract(totalSaved());
    }

    /** Memvalidasi input, lalu membuat target beserta setoran awalnya. */
    public SavingsGoal create(String name, String target, String initial, String deadline,
                              String description) {
        SavingsGoal goal = new SavingsGoal(0, name,
                users.load().getCurrency().parse(target, "Target amount"),
                InputParser.date(deadline, "Deadline"), description);
        if (goal.getDeadline().isBefore(LocalDate.now())) {
            throw new ValidationException("Deadline cannot be in the past.");
        }
        BigDecimal start = BigDecimal.ZERO.setScale(2);
        if (initial != null && !initial.isBlank() && !initial.trim().equals("0")) {
            start = users.load().getCurrency().parse(initial, "Current amount");
            goal.contribute(start);
            requireAvailable(start);
        }
        return savings.save(goal, start, LocalDate.now());
    }

    /** Mengubah target; nilainya tidak boleh lebih kecil dari yang sudah ditabung. */
    public void update(SavingsGoal goal, String name, String target, String deadline,
                       String description) {
        BigDecimal newTarget = users.load().getCurrency().parse(target, "Target amount");
        if (newTarget.compareTo(goal.getCurrentAmount()) < 0) {
            throw new ValidationException("Target cannot be lower than the amount already saved.");
        }
        savings.update(new SavingsGoal(goal.getId(), name, newTarget,
                InputParser.date(deadline, "Deadline"), description));
    }

    /** Menambah setoran jika tidak melebihi sisa target maupun saldo tersedia. */
    public void contribute(SavingsGoal goal, String amountText) {
        BigDecimal amount = users.load().getCurrency().parse(amountText, "Contribution");
        // Data dimuat ulang agar layar yang belum diperbarui tidak membuat target terisi berlebih.
        SavingsGoal current = findAll().stream().filter(g -> g.getId() == goal.getId()).findFirst()
                .orElseThrow(() -> new ValidationException("This goal no longer exists."));
        if (current.isCompleted()) {
            throw new ValidationException("This goal is already complete.");
        }
        current.contribute(amount);
        requireAvailable(amount);
        savings.addContribution(goal.getId(), amount, LocalDate.now());
    }

    /** Menghapus target mengembalikan uang yang disisihkan ke saldo tersedia. */
    public void delete(SavingsGoal goal) {
        savings.delete(goal.getId());
    }

    /** Menolak jika saldo yang belum disisihkan tidak mencukupi. */
    private void requireAvailable(BigDecimal amount) {
        BigDecimal available = availableBalance();
        if (amount.compareTo(available) > 0) {
            throw new ValidationException("Not enough available balance. You have "
                    + users.load().getCurrency().format(available) + " that is not already saved.");
        }
    }
}
