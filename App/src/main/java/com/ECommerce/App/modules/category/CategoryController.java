package com.ECommerce.App.modules.category;

import com.ECommerce.App.modules.admin.AdminAuditService;
import com.ECommerce.App.modules.category.dto.CategoryRequest;
import com.ECommerce.App.modules.category.dto.CategoryResponse;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

	private final CategoryService categoryService;
	private final AdminAuditService auditService;

	public CategoryController(CategoryService categoryService, AdminAuditService auditService) {
		this.categoryService = categoryService;
		this.auditService = auditService;
	}

	@GetMapping
	public List<CategoryResponse> findAll() {
		return categoryService.findAll();
	}

	@GetMapping("/{id}")
	public CategoryResponse findById(@PathVariable Long id) {
		return categoryService.findById(id);
	}

	@PostMapping
	@Transactional
	public ResponseEntity<CategoryResponse> create(
			@Valid @RequestBody CategoryRequest request,
			Authentication authentication) {
		CategoryResponse category = categoryService.create(request);
		auditService.record(authentication, "CATEGORY_CREATED", "CATEGORY", category.id().toString(),
				"Created category " + category.name());
		return ResponseEntity.created(URI.create("/api/categories/" + category.id())).body(category);
	}

	@PutMapping("/{id}")
	@Transactional
	public CategoryResponse update(
			@PathVariable Long id,
			@Valid @RequestBody CategoryRequest request,
			Authentication authentication) {
		CategoryResponse category = categoryService.update(id, request);
		auditService.record(authentication, "CATEGORY_UPDATED", "CATEGORY", id.toString(),
				"Updated category " + category.name());
		return category;
	}

	@DeleteMapping("/{id}")
	@Transactional
	public ResponseEntity<Void> delete(@PathVariable Long id, Authentication authentication) {
		CategoryResponse category = categoryService.findById(id);
		categoryService.delete(id);
		auditService.record(authentication, "CATEGORY_DELETED", "CATEGORY", id.toString(),
				"Deleted category " + category.name());
		return ResponseEntity.noContent().build();
	}
}
