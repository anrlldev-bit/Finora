package service;

import exception.CategoryInUseException;
import exception.DuplicateDataException;
import exception.ValidationException;
import interfaces.CategoryRepository;
import java.util.List;
import model.Category;

public class CategoryService {
    private final CategoryRepository repository;

    public CategoryService(CategoryRepository repository) {
        this.repository = repository;
    }

    public List<Category> findAll() {
        return repository.findAll();
    }

    public List<Category> findByType(String type) {
        return findAll().stream().filter(c -> c.getType().equals(type)).toList();
    }

    /** Creates (id 0) or edits a category. */
    public Category save(int id, String name, String type, String icon, String color) {
        Category category = new Category(id, name, type, icon, color);
        for (Category other : findAll()) {
            if (other.getId() != id && other.getType().equals(type)
                    && other.getName().equalsIgnoreCase(category.getName())) {
                throw new DuplicateDataException("A category with this name already exists.");
            }
            if (id != 0 && other.getId() == id && !other.getType().equals(type) && usage(other) > 0) {
                throw new ValidationException("The type of a category in use cannot be changed.");
            }
        }
        if (id == 0) {
            return repository.save(category);
        }
        repository.update(category);
        return category;
    }

    public int usage(Category category) {
        return repository.countTransactions(category.getId());
    }

    /**
     * Deletes a category. If transactions use it, a replacement of the same type is required.
     * Budgets of the deleted category are removed with it.
     */
    public void delete(Category category, Category replacement) {
        int used = usage(category);
        if (used > 0 && replacement == null) {
            throw new CategoryInUseException("\"" + category.getName() + "\" is used by " + used
                    + " transaction(s). Choose a category to move them to.");
        }
        if (replacement != null && (replacement.equals(category)
                || !replacement.getType().equals(category.getType()))) {
            throw new ValidationException("The replacement must be a different category of the same type.");
        }
        if (findByType(category.getType()).size() <= 1) {
            throw new ValidationException("At least one category of each type is required.");
        }
        repository.delete(category.getId(), used > 0 ? replacement.getId() : null);
    }
}
