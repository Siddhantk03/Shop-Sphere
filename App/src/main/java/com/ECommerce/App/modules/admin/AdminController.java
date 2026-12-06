package com.ECommerce.App.modules.admin;

import com.ECommerce.App.common.exception.ResourceNotFoundException;
import com.ECommerce.App.modules.admin.dto.AdminAuditResponse;
import com.ECommerce.App.modules.admin.dto.AdminCustomerResponse;
import com.ECommerce.App.modules.admin.dto.AdminDashboardResponse;
import com.ECommerce.App.modules.admin.dto.AdminOrderResponse;
import com.ECommerce.App.modules.admin.dto.AdminPaymentResponse;
import com.ECommerce.App.modules.admin.dto.AdminProductResponse;
import com.ECommerce.App.modules.admin.dto.AdminRoleRequest;
import com.ECommerce.App.modules.admin.dto.AdminUserResponse;
import com.ECommerce.App.modules.admin.dto.ArchiveRequest;
import com.ECommerce.App.modules.admin.dto.FulfillmentRequest;
import com.ECommerce.App.modules.admin.dto.PageResponse;
import com.ECommerce.App.modules.admin.dto.StockAdjustmentRequest;
import com.ECommerce.App.modules.category.CategoryService;
import com.ECommerce.App.modules.category.dto.CategoryRequest;
import com.ECommerce.App.modules.category.dto.CategoryResponse;
import com.ECommerce.App.modules.order.CustomerOrder;
import com.ECommerce.App.modules.order.CustomerOrderRepository;
import com.ECommerce.App.modules.order.FulfillmentStatus;
import com.ECommerce.App.modules.order.OrderStatus;
import com.ECommerce.App.modules.payment.AdminRefundService;
import com.ECommerce.App.modules.payment.CustomerPayment;
import com.ECommerce.App.modules.payment.CustomerPaymentRepository;
import com.ECommerce.App.modules.payment.PaymentRefund;
import com.ECommerce.App.modules.payment.PaymentRefundRepository;
import com.ECommerce.App.modules.payment.dto.CreateRefundRequest;
import com.ECommerce.App.modules.payment.dto.RefundResponse;
import com.ECommerce.App.modules.promotion.AdminPromotionService;
import com.ECommerce.App.modules.promotion.Promotion;
import com.ECommerce.App.modules.promotion.dto.PromotionRequest;
import com.ECommerce.App.modules.promotion.dto.PromotionResponse;
import com.ECommerce.App.modules.product.Product;
import com.ECommerce.App.modules.product.ProductRepository;
import com.ECommerce.App.modules.product.ProductService;
import com.ECommerce.App.modules.product.dto.ProductRequest;
import com.ECommerce.App.modules.user.User;
import com.ECommerce.App.modules.user.UserRepository;
import com.ECommerce.App.modules.user.UserRole;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@Validated
@Transactional(readOnly = true)
public class AdminController {

	private static final int LOW_STOCK_THRESHOLD = 5;

	private final AdminAuditService auditService;
	private final AdminAuditLogRepository auditRepository;
	private final AdminUserService adminUserService;
	private final AdminPromotionService adminPromotionService;
	private final CustomerPaymentRepository paymentRepository;
	private final PaymentRefundRepository refundRepository;
	private final CategoryService categoryService;
	private final CustomerOrderRepository orderRepository;
	private final AdminRefundService refundService;
	private final ProductRepository productRepository;
	private final ProductService productService;
	private final UserRepository userRepository;

	public AdminController(
			AdminAuditService auditService,
			AdminAuditLogRepository auditRepository,
			AdminUserService adminUserService,
			AdminPromotionService adminPromotionService,
			CategoryService categoryService,
			CustomerPaymentRepository paymentRepository,
			PaymentRefundRepository refundRepository,
			CustomerOrderRepository orderRepository,
			AdminRefundService refundService,
			ProductRepository productRepository,
			ProductService productService,
			UserRepository userRepository) {
		this.auditService = auditService;
		this.auditRepository = auditRepository;
		this.adminUserService = adminUserService;
		this.adminPromotionService = adminPromotionService;
		this.paymentRepository = paymentRepository;
		this.refundRepository = refundRepository;
		this.categoryService = categoryService;
		this.orderRepository = orderRepository;
		this.refundService = refundService;
		this.productRepository = productRepository;
		this.productService = productService;
		this.userRepository = userRepository;
	}

	@GetMapping("/dashboard")
	public AdminDashboardResponse dashboard(
			@RequestParam(required = false) LocalDate from,
			@RequestParam(required = false) LocalDate to) {
		LocalDate endDate = to == null ? LocalDate.now(ZoneOffset.UTC) : to;
		LocalDate startDate = from == null ? endDate.minusDays(29) : from;
		if (startDate.isAfter(endDate) || startDate.plusDays(365).isBefore(endDate)) {
			throw new IllegalArgumentException("Date range must be ordered and no longer than 366 days.");
		}
		Instant start = startDate.atStartOfDay().toInstant(ZoneOffset.UTC);
		Instant end = endDate.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
		List<AdminDashboardResponse.LowStockItem> lowStock = productRepository
				.findLowStock(LOW_STOCK_THRESHOLD, PageRequest.of(0, 5))
				.stream()
				.map(product -> new AdminDashboardResponse.LowStockItem(
						product.getId(), product.getName(), product.getAvailableStockQuantity(), LOW_STOCK_THRESHOLD))
				.toList();
		List<AdminDashboardResponse.RecentActivity> activity = auditRepository
				.findAllByOrderByCreatedAtDesc(PageRequest.of(0, 8))
				.getContent()
				.stream()
				.map(entry -> new AdminDashboardResponse.RecentActivity(
						entry.getAction(),
						entry.getEntityType(),
						entry.getSummary(),
						entry.getActorEmail(),
						entry.getCreatedAt().toString()))
				.toList();
		return new AdminDashboardResponse(
				startDate,
				endDate,
				"Revenue includes Razorpay-verified paid orders created within this UTC date range; refunds are not deducted.",
				orderRepository.sumPaidAmountBetween(OrderStatus.PAID, start, end),
				orderRepository.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(start, end),
				orderRepository.countByStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
						OrderStatus.PAID, start, end),
				userRepository.countByRole(UserRole.CUSTOMER),
				productRepository.countByArchivedFalse(),
				lowStock,
				activity);
	}

	@GetMapping("/products")
	public PageResponse<AdminProductResponse> products(
			@RequestParam(defaultValue = "") String q,
			@RequestParam(defaultValue = "false") boolean includeArchived,
			@Min(0) @RequestParam(defaultValue = "0") int page,
			@Min(1) @Max(100) @RequestParam(defaultValue = "25") int size) {
		Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
		Page<Product> results;
		if (includeArchived) {
			results = productRepository.findAllByNameContainingIgnoreCase(q.trim(), pageable);
		} else {
			results = productRepository.findAllByNameContainingIgnoreCaseAndArchivedFalse(q.trim(), pageable);
		}
		return PageResponse.from(results.map(AdminProductResponse::from));
	}

	@PostMapping("/products")
	@ResponseStatus(HttpStatus.CREATED)
	@Transactional
	public AdminProductResponse createProduct(
			@Valid @RequestBody ProductRequest request,
			Authentication authentication) {
		var response = productService.create(request);
		Product product = requireProduct(response.id());
		auditService.record(authentication, "PRODUCT_CREATED", "PRODUCT", product.getId().toString(),
				"Created product " + product.getName());
		return AdminProductResponse.from(product);
	}

	@PutMapping("/products/{id}")
	@Transactional
	public AdminProductResponse updateProduct(
			@PathVariable Long id,
			@Valid @RequestBody ProductRequest request,
			Authentication authentication) {
		productService.update(id, request);
		Product product = requireProduct(id);
		auditService.record(authentication, "PRODUCT_UPDATED", "PRODUCT", id.toString(),
				"Updated product " + product.getName() + " and its catalog details");
		return AdminProductResponse.from(product);
	}

	@PatchMapping("/products/{id}/archive")
	@Transactional
	public AdminProductResponse archiveProduct(
			@PathVariable Long id,
			@Valid @RequestBody ArchiveRequest request,
			Authentication authentication) {
		productService.setArchived(id, request.archived());
		Product product = requireProduct(id);
		auditService.record(authentication,
				request.archived() ? "PRODUCT_ARCHIVED" : "PRODUCT_RESTORED",
				"PRODUCT", id.toString(),
				(request.archived() ? "Archived " : "Restored ") + product.getName());
		return AdminProductResponse.from(product);
	}

	@DeleteMapping("/products/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Transactional
	public void deleteProduct(@PathVariable Long id, Authentication authentication) {
		Product product = requireProduct(id);
		productService.delete(id);
		auditService.record(authentication, "PRODUCT_DELETED", "PRODUCT", id.toString(),
				"Deleted product " + product.getName());
	}

	@PostMapping("/products/{id}/stock-adjustments")
	@Transactional
	public AdminProductResponse adjustStock(
			@PathVariable Long id,
			@Valid @RequestBody StockAdjustmentRequest request,
			Authentication authentication) {
		if (request.adjustment() == 0) {
			throw new IllegalArgumentException("Stock adjustment cannot be zero.");
		}
		Product product = productService.adjustStock(id, request.adjustment());
		auditService.record(authentication, "STOCK_ADJUSTED", "PRODUCT", id.toString(),
				"Stock changed by " + request.adjustment() + " units; reason: " + request.reason().trim());
		return AdminProductResponse.from(product);
	}

	@GetMapping("/categories")
	public List<CategoryResponse> categories() {
		return categoryService.findAll();
	}

	@PostMapping("/categories")
	@ResponseStatus(HttpStatus.CREATED)
	@Transactional
	public CategoryResponse createCategory(
			@Valid @RequestBody CategoryRequest request,
			Authentication authentication) {
		CategoryResponse category = categoryService.create(request);
		auditService.record(authentication, "CATEGORY_CREATED", "CATEGORY", category.id().toString(),
				"Created category " + category.name());
		return category;
	}

	@PutMapping("/categories/{id}")
	@Transactional
	public CategoryResponse updateCategory(
			@PathVariable Long id,
			@Valid @RequestBody CategoryRequest request,
			Authentication authentication) {
		CategoryResponse category = categoryService.update(id, request);
		auditService.record(authentication, "CATEGORY_UPDATED", "CATEGORY", id.toString(),
				"Updated category " + category.name());
		return category;
	}

	@DeleteMapping("/categories/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Transactional
	public void deleteCategory(@PathVariable Long id, Authentication authentication) {
		CategoryResponse category = categoryService.findById(id);
		categoryService.delete(id);
		auditService.record(authentication, "CATEGORY_DELETED", "CATEGORY", id.toString(),
				"Deleted category " + category.name());
	}

	@GetMapping("/orders")
	public PageResponse<AdminOrderResponse> orders(
			@RequestParam(defaultValue = "") String q,
			@Min(0) @RequestParam(defaultValue = "0") int page,
			@Min(1) @Max(100) @RequestParam(defaultValue = "25") int size) {
		Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
		Page<CustomerOrder> results = q.isBlank()
				? orderRepository.findAllByOrderByCreatedAtDesc(pageable)
				: orderRepository.findByRazorpayOrderIdContainingIgnoreCaseOrUser_EmailContainingIgnoreCaseOrderByCreatedAtDesc(
						q.trim(), q.trim(), pageable);
		return PageResponse.from(results.map(AdminOrderResponse::from));
	}

	@GetMapping("/orders/{id}")
	public AdminOrderResponse order(@PathVariable Long id) {
		return AdminOrderResponse.from(orderRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Order", id)));
	}

	@GetMapping("/orders/{id}/payment")
	public AdminPaymentResponse paymentDetails(@PathVariable Long id) {
		CustomerPayment payment = paymentRepository.findFirstByCustomerOrder_Id(id)
				.orElseThrow(() -> new ResourceNotFoundException("Payment", id));
		List<PaymentRefund> refunds = refundRepository.findAllByPayment_IdOrderByRequestedAtDesc(payment.getId());
		return AdminPaymentResponse.from(payment, refunds);
	}

	@PatchMapping("/orders/{id}/fulfillment")
	@Transactional
	public AdminOrderResponse updateFulfillment(
			@PathVariable Long id,
			@Valid @RequestBody FulfillmentRequest request,
			Authentication authentication) {
		CustomerOrder order = orderRepository.findByIdForUpdate(id)
				.orElseThrow(() -> new ResourceNotFoundException("Order", id));
		FulfillmentStatus previous = order.getFulfillmentStatus();
		order.updateFulfillmentStatus(request.status());
		if (previous != order.getFulfillmentStatus()) {
			auditService.record(authentication, "ORDER_FULFILLMENT_UPDATED", "ORDER", id.toString(),
					"Fulfillment advanced from " + previous + " to " + order.getFulfillmentStatus());
		}
		return AdminOrderResponse.from(order);
	}

	@PostMapping("/orders/{id}/refunds")
	@Transactional
	public RefundResponse requestRefund(
			@PathVariable Long id,
			@Valid @RequestBody CreateRefundRequest request,
			Authentication authentication) {
		RefundResponse response = refundService.requestRefund(
				id, request.amountPaise(), request.idempotencyKey(), authentication.getName());
		auditService.record(authentication, "REFUND_REQUESTED", "ORDER", id.toString(),
				"Refund request " + response.id() + " for " + response.amountPaise()
						+ " paise is " + response.status());
		return response;
	}

	@PostMapping("/refunds/{id}/refresh")
	@Transactional
	public RefundResponse refreshRefund(@PathVariable Long id, Authentication authentication) {
		RefundResponse response = refundService.refreshRefund(id);
		auditService.record(authentication, "REFUND_STATUS_CHECKED", "REFUND", id.toString(),
				"Provider-confirmed refund status is " + response.status());
		return response;
	}

	@GetMapping("/customers")
	public PageResponse<AdminCustomerResponse> customers(
			@RequestParam(defaultValue = "") String q,
			@Min(0) @RequestParam(defaultValue = "0") int page,
			@Min(1) @Max(100) @RequestParam(defaultValue = "25") int size) {
		Page<User> results = userRepository.findByRoleAndEmailContainingIgnoreCase(
				UserRole.CUSTOMER,
				q.trim(),
				PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id")));
		return PageResponse.from(results.map(user ->
				AdminCustomerResponse.from(user, orderRepository.countByUser_Id(user.getId()))));
	}

	@GetMapping("/customers/{id}/orders")
	public PageResponse<AdminOrderResponse> customerOrders(
			@PathVariable Long id,
			@Min(0) @RequestParam(defaultValue = "0") int page,
			@Min(1) @Max(100) @RequestParam(defaultValue = "25") int size) {
		User customer = userRepository.findById(id)
				.filter(user -> user.getRole() == UserRole.CUSTOMER)
				.orElseThrow(() -> new ResourceNotFoundException("Customer", id));
		Page<CustomerOrder> orders = orderRepository.findAllByUser_IdOrderByCreatedAtDesc(
				customer.getId(), PageRequest.of(page, size));
		return PageResponse.from(orders.map(AdminOrderResponse::from));
	}

	@GetMapping("/admins")
	public PageResponse<AdminUserResponse> admins(
			@Min(0) @RequestParam(defaultValue = "0") int page,
			@Min(1) @Max(100) @RequestParam(defaultValue = "25") int size) {
		return PageResponse.from(adminUserService.findAdmins(
				PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id")))
				.map(AdminUserResponse::from));
	}

	@GetMapping("/promotions")
	public PageResponse<PromotionResponse> promotions(
			@Min(0) @RequestParam(defaultValue = "0") int page,
			@Min(1) @Max(100) @RequestParam(defaultValue = "25") int size) {
		return PageResponse.from(adminPromotionService.findAll(
				PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id")))
				.map(PromotionResponse::from));
	}

	@PostMapping("/promotions")
	@ResponseStatus(HttpStatus.CREATED)
	@Transactional
	public PromotionResponse createPromotion(
			@Valid @RequestBody PromotionRequest request,
			Authentication authentication) {
		Promotion promotion = adminPromotionService.create(request);
		auditService.record(authentication, "PROMOTION_CREATED", "PROMOTION",
				promotion.getId().toString(), "Created promotion " + promotion.getCode());
		return PromotionResponse.from(promotion);
	}

	@PutMapping("/promotions/{id}")
	@Transactional
	public PromotionResponse updatePromotion(
			@PathVariable Long id,
			@Valid @RequestBody PromotionRequest request,
			Authentication authentication) {
		Promotion promotion = adminPromotionService.update(id, request);
		auditService.record(authentication, "PROMOTION_UPDATED", "PROMOTION",
				id.toString(), "Updated promotion " + promotion.getCode());
		return PromotionResponse.from(promotion);
	}

	@DeleteMapping("/promotions/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Transactional
	public void deletePromotion(@PathVariable Long id, Authentication authentication) {
		Promotion promotion = promotionToDelete(id);
		adminPromotionService.delete(id);
		auditService.record(authentication, "PROMOTION_DELETED", "PROMOTION",
				id.toString(), "Deleted promotion " + promotion.getCode());
	}

	@PutMapping("/users/{id}/role")
	@Transactional
	public AdminUserResponse updateRole(
			@PathVariable Long id,
			@Valid @RequestBody AdminRoleRequest request,
			Authentication authentication) {
		User user = adminUserService.updateRole(id, request.role());
		auditService.record(authentication, "USER_ROLE_UPDATED", "USER", id.toString(),
				"Set " + user.getEmail() + " role to " + user.getRole());
		return AdminUserResponse.from(user);
	}

	@GetMapping("/audit")
	public PageResponse<AdminAuditResponse> audit(
			@RequestParam(defaultValue = "") String q,
			@Min(0) @RequestParam(defaultValue = "0") int page,
			@Min(1) @Max(100) @RequestParam(defaultValue = "25") int size) {
		return PageResponse.from(auditService.find(
				q,
				PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")))
				.map(AdminAuditResponse::from));
	}

	private Product requireProduct(Long id) {
		return productRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Product", id));
	}

	private Promotion promotionToDelete(Long id) {
		return adminPromotionService.findById(id);
	}
}
