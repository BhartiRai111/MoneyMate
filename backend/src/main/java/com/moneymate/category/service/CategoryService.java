package com.moneymate.category.service;

import com.moneymate.category.dto.CategoryRequest;
import com.moneymate.category.dto.CategoryResponse;
import com.moneymate.category.entity.Category;
import com.moneymate.category.repository.CategoryRepository;
import com.moneymate.common.exception.ApiException;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoryService {

    private static final List<String> DEFAULT_EXPENSE =
            List.of("Food", "Shopping", "Travel", "Rent", "Healthcare", "Education", "Entertainment", "Bills", "Other");
    private static final List<String> DEFAULT_INCOME =
            List.of("Salary", "Freelancing", "Business", "Investment", "Gift", "Other");

    public static final String SAVINGS = "Savings";
    public static final String SAVINGS_WITHDRAWAL = "Savings Withdrawal";

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    /** Called once when the user verifies their email: default categories plus the two system categories used by goals. */
    @Transactional
    public void createDefaults(Long userId) {
        DEFAULT_EXPENSE.forEach(name -> categoryRepository.save(build(userId, name, Category.EXPENSE, true, false)));
        DEFAULT_INCOME.forEach(name -> categoryRepository.save(build(userId, name, Category.INCOME, true, false)));
        categoryRepository.save(build(userId, SAVINGS, Category.EXPENSE, false, true));
        categoryRepository.save(build(userId, SAVINGS_WITHDRAWAL, Category.INCOME, false, true));
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> list(Long userId, String type, boolean includeArchived, boolean includeSystem) {
        return categoryRepository.search(userId, type, includeArchived, includeSystem).stream()
                .map(CategoryResponse::from).toList();
    }

    @Transactional
    public CategoryResponse create(Long userId, CategoryRequest request) {
        if (request.type() == null) {
            throw ApiException.badRequest("VALIDATION_FAILED", "Type is required");
        }
        String name = request.name().trim();
        if (categoryRepository.existsByUserIdAndTypeAndNameIgnoreCase(userId, request.type(), name)) {
            throw duplicate();
        }
        Category category = build(userId, name, request.type(), false, false);
        category.setIcon(request.icon());
        category.setColor(request.color());
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponse update(Long userId, Long id, CategoryRequest request) {
        Category category = loadEditable(userId, id);
        String name = request.name().trim();
        if (categoryRepository.existsByUserIdAndTypeAndNameIgnoreCaseAndIdNot(userId, category.getType(), name, id)) {
            throw duplicate();
        }
        category.setName(name);
        category.setIcon(request.icon());
        category.setColor(request.color());
        return CategoryResponse.from(category);
    }

    /** Unused category is deleted for good; a used one is archived so old transactions keep their category. */
    @Transactional
    public void delete(Long userId, Long id) {
        Category category = loadEditable(userId, id);
        if (categoryRepository.isInUse(id)) {
            category.setArchived(true);
        } else {
            categoryRepository.delete(category);
        }
    }

    @Transactional
    public CategoryResponse restore(Long userId, Long id) {
        Category category = loadEditable(userId, id);
        category.setArchived(false);
        return CategoryResponse.from(category);
    }

    /** Used by other modules to check a category belongs to the user, matches the type and is not archived. */
    @Transactional(readOnly = true)
    public Category requireUsable(Long userId, Long id, String type) {
        Category category = categoryRepository.findByIdAndUserId(id, userId)
                .filter(c -> c.getType().equals(type))
                .orElseThrow(() -> ApiException.badRequest("INVALID_CATEGORY", "Choose a valid category for this type."));
        if (category.isArchived()) {
            throw ApiException.badRequest("CATEGORY_ARCHIVED", "This category is archived.");
        }
        return category;
    }

    /** Used by other modules to show category names; only the user's own categories are returned. */
    @Transactional(readOnly = true)
    public Map<Long, Category> findByIds(Long userId, Collection<Long> ids) {
        return categoryRepository.findByUserIdAndIdIn(userId, ids).stream()
                .collect(Collectors.toMap(Category::getId, Function.identity()));
    }

    /** Ids of the user's Savings / Savings Withdrawal categories, which are left out of income and spending analysis. */
    @Transactional(readOnly = true)
    public List<Long> systemCategoryIds(Long userId) {
        return categoryRepository.findByUserIdAndSystemTrue(userId).stream().map(Category::getId).toList();
    }

    /** The Savings (EXPENSE) or Savings Withdrawal (INCOME) category of the user, used for goal deposits and withdrawals. */
    @Transactional(readOnly = true)
    public Long systemCategoryId(Long userId, String type) {
        return categoryRepository.findByUserIdAndSystemTrueAndType(userId, type)
                .orElseThrow(() -> ApiException.badRequest("SYSTEM_CATEGORY_MISSING", "Savings categories are missing for this account."))
                .getId();
    }

    private Category loadEditable(Long userId, Long id) {
        Category category = categoryRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("CATEGORY_NOT_FOUND", "Category not found."));
        if (category.isSystem()) {
            throw ApiException.forbidden("SYSTEM_CATEGORY", "System categories cannot be changed.");
        }
        return category;
    }

    private static Category build(Long userId, String name, String type, boolean isDefault, boolean isSystem) {
        Category category = new Category();
        category.setUserId(userId);
        category.setName(name);
        category.setType(type);
        category.setDefaultCategory(isDefault);
        category.setSystem(isSystem);
        return category;
    }

    private static ApiException duplicate() {
        return ApiException.conflict("CATEGORY_EXISTS", "A category with this name already exists.");
    }
}
