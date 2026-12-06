package com.ECommerce.App.modules.category;

import com.ECommerce.App.common.exception.ResourceConflictException;
import com.ECommerce.App.common.exception.ResourceNotFoundException;
import com.ECommerce.App.modules.category.dto.CategoryRequest;
import com.ECommerce.App.modules.category.dto.CategoryResponse;
import com.ECommerce.App.modules.product.ProductRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CategoryService {

	private final CategoryRepository categoryRepository;
	private final ProductRepository productRepository;

	public CategoryService(CategoryRepository categoryRepository, ProductRepository productRepository) {
		this.categoryRepository = categoryRepository;
		this.productRepository = productRepository;
	}

	@Transactional(readOnly = true)
	public List<CategoryResponse> findAll() {
		return categoryRepository.findAllByOrderByNameAsc().stream().map(this::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public CategoryResponse findById(Long id) {
		return toResponse(getCategory(id));
	}

	public CategoryResponse create(CategoryRequest request) {
		Category category = new Category(request.name(), request.description());
		return toResponse(categoryRepository.save(category));
	}

	public CategoryResponse update(Long id, CategoryRequest request) {
		Category category = getCategory(id);
		category.update(request.name(), request.description());
		return toResponse(categoryRepository.save(category));
	}

	public void delete(Long id) {
		Category category = getCategory(id);
		if (productRepository.existsByCategory_Id(id)) {
			throw new ResourceConflictException("Category is assigned to one or more products");
		}
		categoryRepository.delete(category);
	}

	private Category getCategory(Long id) {
		return categoryRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Category", id));
	}

	private CategoryResponse toResponse(Category category) {
		return new CategoryResponse(
				category.getId(),
				category.getName(),
				category.getDescription(),
				category.getSlug(),
				category.getImageUrl());
	}
}
