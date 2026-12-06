package com.ECommerce.App.modules.product;

import com.ECommerce.App.modules.admin.AdminAuditService;
import com.ECommerce.App.modules.product.dto.ProductRequest;
import com.ECommerce.App.modules.product.dto.ProductResponse;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products")
public class ProductController {

	private final ProductService productService;
	private final AdminAuditService auditService;

	public ProductController(ProductService productService, AdminAuditService auditService) {
		this.productService = productService;
		this.auditService = auditService;
	}

	@GetMapping
	public List<ProductResponse> findAll(@RequestParam(required = false) Long categoryId) {
		return productService.findAll(categoryId);
	}

	@GetMapping("/{id}")
	public ProductResponse findById(@PathVariable Long id) {
		return productService.findById(id);
	}

	@PostMapping
	@Transactional
	public ResponseEntity<ProductResponse> create(
			@Valid @RequestBody ProductRequest request,
			Authentication authentication) {
		ProductResponse product = productService.create(request);
		auditService.record(authentication, "PRODUCT_CREATED", "PRODUCT", product.id().toString(),
				"Created product " + product.name());
		return ResponseEntity.created(URI.create("/api/products/" + product.id())).body(product);
	}

	@PutMapping("/{id}")
	@Transactional
	public ProductResponse update(
			@PathVariable Long id,
			@Valid @RequestBody ProductRequest request,
			Authentication authentication) {
		ProductResponse product = productService.update(id, request);
		auditService.record(authentication, "PRODUCT_UPDATED", "PRODUCT", id.toString(),
				"Updated product " + product.name() + " and its catalog details");
		return product;
	}

	@DeleteMapping("/{id}")
	@Transactional
	public ResponseEntity<Void> delete(@PathVariable Long id, Authentication authentication) {
		ProductResponse product = productService.findById(id);
		productService.delete(id);
		auditService.record(authentication, "PRODUCT_DELETED", "PRODUCT", id.toString(),
				"Deleted product " + product.name());
		return ResponseEntity.noContent().build();
	}
}
