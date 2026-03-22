package com.ecom.service.impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.ecom.model.Category;
import com.ecom.repository.CategoryRepository;
import com.ecom.service.CategoryService;

@Service
public class CotegoryServiceImpl implements CategoryService{

	@Autowired
	private CategoryRepository categoryRepository;
	
	@Override
	public Category saveCategory(Category category) {
		
		return categoryRepository.save(category);
	}
	

	@Override
	public List<Category> getAllCategory() {
		
		return categoryRepository.findAll();
	}


	@Override
    public boolean existCategory(String name) {
        return categoryRepository.existsByName(name);
    }


	@Override
	public boolean deleteCategory(int id) {
		Category category = categoryRepository.findById(id).orElse(null);
		
		if(category != null) {
			categoryRepository.delete(category);
			
			return true;
		}
		return false;
	}


	@Override
	public Category getCategoryById(int id) {
		Category category = categoryRepository.findById(id).orElse(null);
		
		return category;
	}


	@Override
	public List<Category> getAllActiveCategory() {
		
		List<Category> categories = categoryRepository.findByActiveTrue();
		return categories;
	}


	@Override
	public Page<Category> getAllCategorPagination(Integer pageNo, Integer pageSize) {
		Pageable	pageable = PageRequest.of(pageNo, pageSize);
	   	return categoryRepository.findAll(pageable);
	}



}
