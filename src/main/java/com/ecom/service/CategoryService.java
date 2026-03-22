package com.ecom.service;

import java.util.List;

import org.springframework.data.domain.Page;

import com.ecom.model.Category;

public interface CategoryService {

    Category saveCategory(Category category);

    boolean existCategory(String name);

    List<Category> getAllCategory();
    
    boolean deleteCategory(int id);
    
    Category getCategoryById(int id);
    
    List<Category> getAllActiveCategory();
    
    Page<Category> getAllCategorPagination(Integer pageNo, Integer pageSize);
}