package service;

import exception.InsufficientBalanceException;
import exception.InvalidAmountException;
import exception.ValidationException;
import interfaces.SavingsRepository;
import interfaces.TransactionRepository;
import interfaces.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import model.SavingsGoal;
import model.TransactionFilter;
import model.Wallet;

/** Savings goals. Saved money is reserved out of the total balance. */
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

    /** Balance not yet reserved for any goal. */
    public BigDecimal availableBalance() {
        return new Wallet(transactions.find(TransactionFilter.all())).calculateBalance()
                .subtract(totalSaved());
    }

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

    public void update(SavingsGoal goal, String name, String target, String deadline,
                       String description) {
        BigDecimal newTarget = users.load().getCurrency().parse(target, "Target amount");
        if (newTarget.compareTo(goal.getCurrentAmount()) < 0) {
            throw new InvalidAmountException("Target cannot be lower than the amount already saved.");
        }
        savings.update(new SavingsGoal(goal.getId(), name, newTarget,
                InputParser.date(deadline, "Deadline"), description));
    }

    public void contribute(SavingsGoal goal, String amountText) {
        BigDecimal amount = users.load().getCurrency().parse(amountText, "Contribution");
        // Reload so a stale screen cannot over-fill the goal.
        SavingsGoal current = findAll().stream().filter(g -> g.getId() == goal.getId()).findFirst()
                .orElseThrow(() -> new ValidationException("This goal no longer exists."));
        if (current.isCompleted()) {
            throw new ValidationException("This goal is already complete.");
        }
        current.contribute(amount);
        requireAvailable(amount);
        savings.addContribution(goal.getId(), amount, LocalDate.now());
    }

    /** Deleting a goal releases its reserved money back to the available balance. */
    public void delete(SavingsGoal goal) {
        savings.delete(goal.getId());
    }

    private void requireAvailable(BigDecimal amount) {
        BigDecimal available = availableBalance();
        if (amount.compareTo(available) > 0) {
            throw new InsufficientBalanceException("Not enough available balance. You have "
                    + users.load().getCurrency().format(available) + " that is not already saved.");
        }
    }
}
