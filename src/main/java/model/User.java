package model;

import exception.ValidationException;
import model.Money.Currency;

/** The person using the application and their preferences. */
public class User {
    private int id;
    private String name;
    private Currency currency;
    private boolean darkMode;
    private int warningThreshold;
    private boolean confirmOverBudget;

    public User(int id, String name, Currency currency, boolean darkMode,
                int warningThreshold, boolean confirmOverBudget) {
        this.id = id;
        setName(name);
        setCurrency(currency);
        this.darkMode = darkMode;
        setWarningThreshold(warningThreshold);
        this.confirmOverBudget = confirmOverBudget;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new ValidationException("Your name cannot be empty.");
        }
        if (name.trim().length() > 40) {
            throw new ValidationException("Name must be 40 characters or fewer.");
        }
        this.name = name.trim();
    }

    public Currency getCurrency() {
        return currency;
    }

    public void setCurrency(Currency currency) {
        if (currency == null) {
            throw new ValidationException("Please choose a currency.");
        }
        this.currency = currency;
    }

    public boolean isDarkMode() {
        return darkMode;
    }

    public void setDarkMode(boolean darkMode) {
        this.darkMode = darkMode;
    }

    /** Percentage of a budget at which its status turns to WARNING. */
    public int getWarningThreshold() {
        return warningThreshold;
    }

    public void setWarningThreshold(int warningThreshold) {
        if (warningThreshold < 50 || warningThreshold > 100) {
            throw new ValidationException("Warning threshold must be between 50 and 100.");
        }
        this.warningThreshold = warningThreshold;
    }

    public boolean isConfirmOverBudget() {
        return confirmOverBudget;
    }

    public void setConfirmOverBudget(boolean confirmOverBudget) {
        this.confirmOverBudget = confirmOverBudget;
    }
}
