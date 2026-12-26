package com.autocare.backend.repository;

import com.autocare.backend.entity.ServiceCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ServiceCategoryRepository
        extends JpaRepository<ServiceCategory, Long> {

    boolean existsByCategoryNameIgnoreCase(String categoryName);

    // Fetch only active categories
    List<ServiceCategory> findByActiveTrue();

    // Check whether a category is active
    boolean existsByCategoryIdAndActiveTrue(Long categoryId);
}