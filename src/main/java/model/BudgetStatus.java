package model;

public enum BudgetStatus {
    SAFE("Safe"), WARNING("Warning"), EXCEEDED("Exceeded");

    private final String label;

    BudgetStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
