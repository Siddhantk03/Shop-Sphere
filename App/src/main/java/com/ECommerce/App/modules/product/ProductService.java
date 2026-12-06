package com.ECommerce.App.modules.product;

import com.ECommerce.App.common.exception.ResourceNotFoundException;
import com.ECommerce.App.common.exception.ResourceConflictException;
import com.ECommerce.App.modules.category.Category;
import com.ECommerce.App.modules.category.CategoryRepository;
import com.ECommerce.App.modules.order.CustomerOrderRepository;
import com.ECommerce.App.modules.product.dto.ProductRequest;
import com.ECommerce.App.modules.product.dto.ProductResponse;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ProductService {

	private final ProductRepository productRepository;
	private final CategoryRepository categoryRepository;
	private final CustomerOrderRepository orderRepository;

	public ProductService(
			ProductRepository productRepository,
			CategoryRepository categoryRepository,
			CustomerOrderRepository orderRepository) {
		this.productRepository = productRepository;
		this.categoryRepository = categoryRepository;
		this.orderRepository = orderRepository;
	}

	@Transactional(readOnly = true)
	public List<ProductResponse> findAll(Long categoryId) {
		List<Product> products = categoryId == null
				? productRepository.findAllByArchivedFalse()
				: productRepository.findAllByCategory_IdAndArchivedFalse(categoryId);
		return products.stream().map(this::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public ProductResponse findById(Long id) {
		return toResponse(getProduct(id));
	}

	public ProductResponse create(ProductRequest request) {
		Product product = new Product(
				request.name(),
				request.description(),
				request.price(),
				request.stockQuantity(),
				request.imageUrl(),
				request.externalUrl(),
				getCategory(request.categoryId()));
		return toResponse(productRepository.save(product));
	}

	public ProductResponse update(Long id, ProductRequest request) {
		Product product = productRepository.findByIdForUpdate(id)
				.orElseThrow(() -> new ResourceNotFoundException("Product", id));
		product.update(
				request.name(),
				request.description(),
				request.price(),
				request.stockQuantity(),
				request.imageUrl(),
				request.externalUrl(),
				getCategory(request.categoryId()));
		return toResponse(productRepository.save(product));
	}

	public void delete(Long id) {
		Product product = productRepository.findByIdForUpdate(id)
				.orElseThrow(() -> new ResourceNotFoundException("Product", id));
		if (product.getReservedQuantity() > 0) {
			throw new ResourceConflictException(
					"Product cannot be deleted while checkout has reserved stock.");
		}
		if (orderRepository.existsByItems_Product_Id(id)) {
			throw new ResourceConflictException("Product cannot be deleted because it belongs to an order.");
		}
		productRepository.delete(product);
	}

	public void setArchived(Long id, boolean archived) {
		Product product = productRepository.findByIdForUpdate(id)
				.orElseThrow(() -> new ResourceNotFoundException("Product", id));
		product.setArchived(archived);
		productRepository.save(product);
	}

	public Product adjustStock(Long id, int adjustment) {
		Product product = productRepository.findByIdForUpdate(id)
				.orElseThrow(() -> new ResourceNotFoundException("Product", id));
		product.adjustStock(adjustment);
		return productRepository.save(product);
	}

	private Product getProduct(Long id) {
		return productRepository.findById(id)
				.filter(product -> !product.isArchived())
				.orElseThrow(() -> new ResourceNotFoundException("Product", id));
	}

	private Category getCategory(Long categoryId) {
		if (categoryId == null) {
			return null;
		}
		return categoryRepository.findById(categoryId)
				.orElseThrow(() -> new ResourceNotFoundException("Category", categoryId));
	}

	private ProductResponse toResponse(Product product) {
		Category category = product.getCategory();
		return new ProductResponse(
				product.getId(),
				product.getName(),
				product.getDescription(),
				product.getPrice(),
				product.getAvailableStockQuantity(),
				product.getImageUrl(),
				product.getExternalUrl(),
				category == null ? null : category.getId(),
				category == null ? null : category.getName());
	}
}
