package model;

import exception.ValidationException;

/** Cara pembayaran suatu transaksi. */
public class PaymentMethod {
    private int id;
    private String name;

    public PaymentMethod(int id, String name) {
        this.id = id;
        setName(name);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new ValidationException("Payment method name is required.");
        }
        if (name.trim().length() > 40) {
            throw new ValidationException("Payment method name must be 40 characters or fewer.");
        }
        this.name = name.trim();
    }

    @Override
    public boolean equals(Object other) {
        return this == other || (other instanceof PaymentMethod p && id != 0 && id == p.id);
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }

    @Override
    public String toString() {
        return name;
    }
}
