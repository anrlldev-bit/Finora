package service;

import java.math.BigDecimal;
import model.Budget;
import model.BudgetStatus;

/** A budget together with what has been spent against it. */
public record BudgetProgress(Budget budget, BigDecimal spent, BigDecimal remaining,
                             double percent, BudgetStatus status) {
}
