package model;

import exception.ValidationException;

/** Label untuk transaksi satu jenis, dengan ikon dan warnanya sendiri. */
public class Category {
    private int id;
    private String name;
    private String type;
    private String icon;
    private String color;

    public Category(int id, String name, String type, String icon, String color) {
        this.id = id;
        setName(name);
        setType(type);
        setIcon(icon);
        setColor(color);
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
            throw new ValidationException("Category name is required.");
        }
        if (name.trim().length() > 40) {
            throw new ValidationException("Category name must be 40 characters or fewer.");
        }
        this.name = name.trim();
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        if (type == null || type.isBlank()) {
            throw new ValidationException("Category type is required.");
        }
        this.type = type;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon == null || icon.isBlank() ? "other" : icon;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        if (color == null || !color.matches("#[0-9a-fA-F]{6}")) {
            throw new ValidationException("Colour must look like #1A2B3C.");
        }
        this.color = color;
    }

    /**
     * Identitas ditentukan oleh id database, sehingga kategori dapat dipakai sebagai kunci HashMap.
     */
    @Override
    public boolean equals(Object other) {
        return this == other || (other instanceof Category c && id != 0 && id == c.id);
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
