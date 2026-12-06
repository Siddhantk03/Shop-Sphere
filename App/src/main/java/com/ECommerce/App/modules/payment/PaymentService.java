package com.ECommerce.App.modules.payment;

import com.ECommerce.App.common.exception.InvalidPaymentSignatureException;
import com.ECommerce.App.common.exception.PaymentProviderException;
import com.ECommerce.App.common.exception.ResourceConflictException;
import com.ECommerce.App.common.exception.ResourceNotFoundException;
import com.ECommerce.App.modules.address.Address;
import com.ECommerce.App.modules.address.AddressRepository;
import com.ECommerce.App.modules.cart.Cart;
import com.ECommerce.App.modules.cart.CartItem;
import com.ECommerce.App.modules.cart.CartRepository;
import com.ECommerce.App.modules.order.CustomerOrder;
import com.ECommerce.App.modules.order.CustomerOrderItem;
import com.ECommerce.App.modules.order.CustomerOrderRepository;
import com.ECommerce.App.modules.order.OrderConfirmationNotifier;
import com.ECommerce.App.modules.order.OrderStatus;
import com.ECommerce.App.modules.order.dto.CustomerOrderResponse;
import com.ECommerce.App.modules.payment.dto.CancelPaymentRequest.CancellationReason;
import com.ECommerce.App.modules.payment.dto.CreatePaymentOrderResponse;
import com.ECommerce.App.modules.payment.dto.PaymentResultResponse;
import com.ECommerce.App.modules.payment.dto.VerifyPaymentRequest;
import com.ECommerce.App.modules.product.Product;
import com.ECommerce.App.modules.product.ProductRepository;
import com.ECommerce.App.modules.promotion.PromotionReservation;
import com.ECommerce.App.modules.promotion.PromotionService;
import com.ECommerce.App.modules.user.User;
import com.ECommerce.App.modules.user.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PaymentService {

	private static final String CURRENCY = "INR";

	private final CartRepository cartRepository;
	private final CustomerOrderRepository orderRepository;
	private final CustomerPaymentRepository paymentRepository;
	private final ProductRepository productRepository;
	private final UserRepository userRepository;
	private final AddressRepository addressRepository;
	private final RazorpayGateway razorpayGateway;
	private final PromotionService promotionService;
	private final OrderConfirmationNotifier orderConfirmationNotifier;

	public PaymentService(
			CartRepository cartRepository,
			CustomerOrderRepository orderRepository,
			CustomerPaymentRepository paymentRepository,
			ProductRepository productRepository,
			UserRepository userRepository,
			AddressRepository addressRepository,
			RazorpayGateway razorpayGateway,
			PromotionService promotionService,
			OrderConfirmationNotifier orderConfirmationNotifier) {
		this.cartRepository = cartRepository;
		this.orderRepository = orderRepository;
		this.paymentRepository = paymentRepository;
		this.productRepository = productRepository;
		this.userRepository = userRepository;
		this.addressRepository = addressRepository;
		this.razorpayGateway = razorpayGateway;
		this.promotionService = promotionService;
		this.orderConfirmationNotifier = orderConfirmationNotifier;
	}

	public String getKeyId() {
		return razorpayGateway.getKeyId();
	}

	public CreatePaymentOrderResponse createOrder(String email) {
		return createOrderInternal(email, null, null, false);
	}

	public CreatePaymentOrderResponse createOrder(String email, String promotionCode) {
		return createOrderInternal(email, promotionCode, null, false);
	}

	public CreatePaymentOrderResponse createOrder(String email, String promotionCode, Long addressId) {
		return createOrderInternal(email, promotionCode, addressId, true);
	}

	private CreatePaymentOrderResponse createOrderInternal(
			String email,
			String promotionCode,
			Long addressId,
			boolean requireAddress) {
		User user = getUser(email);
		Cart cart = getCartForUpdate(user.getId());

		if (cart.isCheckoutPending()) {
			CustomerOrder pendingOrder = orderRepository
					.findFirstByUser_IdAndStatusOrderByCreatedAtDesc(user.getId(), OrderStatus.PENDING)
					.orElseThrow(() -> new ResourceConflictException(
							"Your cart has a pending checkout. Please cancel it before starting another."));
			if (requireAddress) {
				Address address = resolveOwnedAddress(user.getId(), addressId, pendingOrder);
				if (address != null) {
					pendingOrder.assignShippingAddress(address);
				}
			}
			return toCreateResponse(pendingOrder);
		}
		if (cart.getItems().isEmpty()) {
			throw new ResourceConflictException("Your cart is empty.");
		}
		Address shippingAddress = requireAddress
				? requireOwnedAddress(user.getId(), addressId)
				: null;

		List<Long> productIds = cart.getItems().stream()
				.map(item -> item.getProduct().getId())
				.distinct()
				.sorted()
				.toList();
		Map<Long, Product> lockedProducts = lockProducts(productIds);
		BigDecimal total = BigDecimal.ZERO;
		for (CartItem item : cart.getItems()) {
			Product product = requireLockedProduct(lockedProducts, item.getProduct().getId());
			if (item.getQuantity() <= 0) {
				throw new ResourceConflictException(
						"Cart contains an invalid quantity for " + product.getName() + ".");
			}
			if (product.isArchived()) {
				throw new ResourceConflictException(product.getName() + " is no longer available.");
			}
			if (item.getQuantity() > product.getAvailableStockQuantity()) {
				throw new ResourceConflictException(
						"Not enough stock is available for " + product.getName() + ".");
			}
			total = total.add(product.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
		}
		long subtotalPaise = total.setScale(2, RoundingMode.UNNECESSARY)
				.movePointRight(2)
				.longValueExact();
		PromotionReservation reservation = promotionService.reserveForCheckout(
				promotionCode, email, subtotalPaise);
		long discountPaise = reservation == null ? 0 : reservation.discountPaise();
		long amountPaise = subtotalPaise - discountPaise;

		RazorpayGateway.RazorpayOrder providerOrder = razorpayGateway.createOrder(amountPaise, CURRENCY);
		if (providerOrder.amount() != amountPaise || !CURRENCY.equals(providerOrder.currency())) {
			throw new PaymentProviderException();
		}

		CustomerOrder customerOrder = new CustomerOrder(
				user,
				providerOrder.id(),
				amountPaise,
				CURRENCY,
				subtotalPaise,
				discountPaise,
				reservation == null ? null : reservation.promotionId(),
				reservation == null ? null : reservation.code());
		for (CartItem item : cart.getItems()) {
			Product product = requireLockedProduct(lockedProducts, item.getProduct().getId());
			product.reserveStock(item.getQuantity());
			customerOrder.addItem(new CustomerOrderItem(customerOrder, product, item.getQuantity()));
		}
		if (shippingAddress != null) {
			customerOrder.assignShippingAddress(shippingAddress);
		}
		orderRepository.save(customerOrder);
		cart.setCheckoutPending(true);
		return toCreateResponse(customerOrder);
	}

	public PaymentResultResponse verifyPayment(String email, VerifyPaymentRequest request) {
		User user = getUser(email);
		orderRepository.findFirstByRazorpayOrderIdAndUser_Id(request.razorpayOrderId(), user.getId())
				.orElseThrow(() -> new ResourceNotFoundException("Payment order", request.razorpayOrderId()));

		Cart cart = getCartForUpdate(user.getId());
		CustomerOrder order = orderRepository
				.findForUpdateByRazorpayOrderIdAndUserId(request.razorpayOrderId(), user.getId())
				.orElseThrow(() -> new ResourceNotFoundException("Payment order", request.razorpayOrderId()));

		if (order.getStatus() == OrderStatus.PAID) {
			CustomerPayment payment = paymentRepository.findFirstByCustomerOrder_Id(order.getId())
					.orElseThrow(() -> new IllegalStateException("A paid order must have a verified payment."));
			if (payment.getRazorpayPaymentId().equals(request.razorpayPaymentId())) {
				return new PaymentResultResponse(
						order.getRazorpayOrderId(),
						order.getStatus(),
						true,
						"Payment was already verified.",
						CustomerOrderResponse.from(order, payment));
			}
			throw new ResourceConflictException("This order has already been paid.");
		}
		if (order.getStatus() != OrderStatus.PENDING) {
			throw new ResourceConflictException("This payment order is no longer pending.");
		}
		if (!razorpayGateway.verifyPaymentSignature(
				request.razorpayOrderId(),
				request.razorpayPaymentId(),
				request.razorpaySignature())) {
			throw new InvalidPaymentSignatureException();
		}

		RazorpayGateway.RazorpayPayment providerPayment = razorpayGateway
				.fetchPayment(request.razorpayPaymentId());
		if (!request.razorpayPaymentId().equals(providerPayment.id())
				|| !order.getRazorpayOrderId().equals(providerPayment.orderId())
				|| providerPayment.amount() != order.getAmountPaise()
				|| !order.getCurrency().equals(providerPayment.currency())) {
			throw new InvalidPaymentSignatureException();
		}
		if (!"captured".equalsIgnoreCase(providerPayment.status())) {
			throw new ResourceConflictException("The payment has not been captured yet.");
		}
		if (paymentRepository.existsByRazorpayPaymentId(providerPayment.id())) {
			throw new ResourceConflictException("This payment has already been applied to another order.");
		}

		Map<Long, Product> lockedProducts = lockProducts(order.getItems().stream()
				.map(item -> item.getProduct().getId())
				.distinct()
				.sorted()
				.toList());
		for (CustomerOrderItem item : order.getItems()) {
			requireLockedProduct(lockedProducts, item.getProduct().getId())
					.consumeReservedStock(item.getQuantity());
		}
		order.markPaid();
		promotionService.consumeReservation(order.getPromotionId());
		CustomerPayment savedPayment = new CustomerPayment(
				order,
				providerPayment.id(),
				providerPayment.amount(),
				providerPayment.currency());
		paymentRepository.save(savedPayment);
		for (CartItem item : List.copyOf(cart.getItems())) {
			cart.removeItem(item);
		}
		cart.setCheckoutPending(false);
		if (!order.isConfirmationNotified()) {
			order.markConfirmationNotified();
			orderConfirmationNotifier.sendConfirmation(order, savedPayment);
		}
		return new PaymentResultResponse(
				order.getRazorpayOrderId(),
				order.getStatus(),
				true,
				"Payment verified successfully.",
				CustomerOrderResponse.from(order, savedPayment));
	}

	public PaymentResultResponse cancelOrder(
			String email,
			String razorpayOrderId,
			CancellationReason reason,
			String paymentId) {
		User user = getUser(email);
		orderRepository.findFirstByRazorpayOrderIdAndUser_Id(razorpayOrderId, user.getId())
				.orElseThrow(() -> new ResourceNotFoundException("Payment order", razorpayOrderId));
		Cart cart = getCartForUpdate(user.getId());
		CustomerOrder order = orderRepository
				.findForUpdateByRazorpayOrderIdAndUserId(razorpayOrderId, user.getId())
				.orElseThrow(() -> new ResourceNotFoundException("Payment order", razorpayOrderId));

		if (order.getStatus() != OrderStatus.PENDING) {
			return new PaymentResultResponse(
					order.getRazorpayOrderId(),
					order.getStatus(),
					order.getStatus() == OrderStatus.PAID,
					order.getStatus() == OrderStatus.PAID
							? "This order has already been paid."
							: "This checkout has already been closed.");
		}
		String providerOrderStatus = razorpayGateway.fetchOrderStatus(order.getRazorpayOrderId());
		if ("paid".equalsIgnoreCase(providerOrderStatus)) {
			throw new ResourceConflictException(
					"Razorpay reports a payment for this order. Complete payment verification before closing checkout.");
		}
		if (reason == CancellationReason.FAILED) {
			if (paymentId == null || paymentId.isBlank()) {
				throw new ResourceConflictException(
						"Razorpay did not provide a payment reference. The checkout reservation is being kept safe.");
			}
			RazorpayGateway.RazorpayPayment failedPayment = razorpayGateway.fetchPayment(paymentId);
			if (!paymentId.equals(failedPayment.id())
					|| !order.getRazorpayOrderId().equals(failedPayment.orderId())
					|| !"failed".equalsIgnoreCase(failedPayment.status())) {
				throw new ResourceConflictException(
						"Razorpay has not confirmed a failed payment for this order.");
			}
		} else if (!"created".equalsIgnoreCase(providerOrderStatus)
				&& !"attempted".equalsIgnoreCase(providerOrderStatus)
				&& !"expired".equalsIgnoreCase(providerOrderStatus)) {
			throw new ResourceConflictException(
					"Razorpay is still processing a payment attempt. Your stock reservation has been kept.");
		}

		Map<Long, Product> lockedProducts = lockProducts(order.getItems().stream()
				.map(item -> item.getProduct().getId())
				.distinct()
				.sorted()
				.toList());
		for (CustomerOrderItem item : order.getItems()) {
			requireLockedProduct(lockedProducts, item.getProduct().getId())
					.releaseReservedStock(item.getQuantity());
		}
		if (reason == CancellationReason.FAILED) {
			order.markFailed();
		} else {
			order.markCancelled();
		}
		promotionService.releaseReservation(order.getPromotionId());
		cart.setCheckoutPending(false);
		return new PaymentResultResponse(
				order.getRazorpayOrderId(),
				order.getStatus(),
				false,
				reason == CancellationReason.FAILED
						? "Payment failed. Your cart is unchanged."
						: "Checkout cancelled. Your cart is unchanged.");
	}

	private CreatePaymentOrderResponse toCreateResponse(CustomerOrder order) {
		return new CreatePaymentOrderResponse(
				order.getRazorpayOrderId(),
				order.getAmountPaise(),
				order.getCurrency(),
				razorpayGateway.getKeyId());
	}

	private User getUser(String email) {
		return userRepository.findFirstByEmailIgnoreCase(email)
				.orElseThrow(() -> new ResourceNotFoundException("User", email));
	}

	private Cart getCartForUpdate(Long userId) {
		return cartRepository.findForUpdateByUserId(userId)
				.orElseThrow(() -> new ResourceNotFoundException("Cart", userId));
	}

	private Map<Long, Product> lockProducts(List<Long> productIds) {
		return productRepository.findAllByIdInForUpdate(productIds).stream()
				.collect(Collectors.toMap(Product::getId, Function.identity()));
	}

	private Product requireLockedProduct(Map<Long, Product> lockedProducts, Long productId) {
		Product product = lockedProducts.get(productId);
		if (product == null) {
			throw new ResourceNotFoundException("Product", productId);
		}
		return product;
	}

	private Address requireOwnedAddress(Long userId, Long addressId) {
		if (addressId == null) {
			throw new ResourceConflictException("Please select a delivery address before proceeding to payment.");
		}
		return addressRepository.findByIdAndUser_Id(addressId, userId)
				.orElseThrow(() -> new ResourceNotFoundException("Address", addressId));
	}

	private Address resolveOwnedAddress(Long userId, Long addressId, CustomerOrder pendingOrder) {
		if (addressId == null) {
			if (pendingOrder.getShippingFullName() == null) {
				throw new ResourceConflictException(
						"Please select a delivery address before proceeding to payment.");
			}
			return null;
		}
		return addressRepository.findByIdAndUser_Id(addressId, userId)
				.orElseThrow(() -> new ResourceNotFoundException("Address", addressId));
	}
}
