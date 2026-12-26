
package com.autocare.backend.service;

import com.autocare.backend.entity.ServiceCategory;
import com.autocare.backend.repository.ServiceCategoryRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ServiceCategoryService {

    private final ServiceCategoryRepository repository;

    public ServiceCategoryService(ServiceCategoryRepository repository) {
        this.repository = repository;
    }

    // Add new category
    public ServiceCategory addCategory(ServiceCategory category) {

        if (repository.existsByCategoryNameIgnoreCase(
                category.getCategoryName())) {
            throw new RuntimeException("Category already exists");
        }

        return repository.save(category);
    }

    // Get all categories
    public List<ServiceCategory> getAllCategories() {
        return repository.findAll();
    }

    // Get category by ID
    public ServiceCategory getCategoryById(Long id) {
        return repository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Category not found"));
    }

    // Update category
    public ServiceCategory updateCategory(
            Long id, ServiceCategory updatedCategory) {

        ServiceCategory existing = getCategoryById(id);

        if (!existing.getCategoryName().equalsIgnoreCase(
                updatedCategory.getCategoryName())
                && repository.existsByCategoryNameIgnoreCase(
                updatedCategory.getCategoryName())) {
            throw new RuntimeException("Category name already exists");
        }

        existing.setCategoryName(updatedCategory.getCategoryName());
        existing.setDescription(updatedCategory.getDescription());
        existing.setActive(updatedCategory.isActive());

        return repository.save(existing);
    }

    // Delete category
    public void deleteCategory(Long id) {

        ServiceCategory existing = getCategoryById(id);

        repository.delete(existing);
    }
}
