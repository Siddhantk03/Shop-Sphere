package com.ECommerce.App.modules.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ECommerce.App.common.exception.InvalidPaymentSignatureException;
import com.ECommerce.App.common.exception.ResourceNotFoundException;
import com.ECommerce.App.modules.address.AddressRepository;
import com.ECommerce.App.modules.cart.Cart;
import com.ECommerce.App.modules.cart.CartItem;
import com.ECommerce.App.modules.cart.CartRepository;
import com.ECommerce.App.modules.order.CustomerOrder;
import com.ECommerce.App.modules.order.CustomerOrderItem;
import com.ECommerce.App.modules.order.CustomerOrderRepository;
import com.ECommerce.App.modules.order.OrderConfirmationNotifier;
import com.ECommerce.App.modules.order.OrderStatus;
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
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTests {

	@Mock
	private CartRepository cartRepository;

	@Mock
	private CustomerOrderRepository orderRepository;

	@Mock
	private CustomerPaymentRepository paymentRepository;

	@Mock
	private ProductRepository productRepository;

	@Mock
	private UserRepository userRepository;

	@Mock
	private AddressRepository addressRepository;

	@Mock
	private RazorpayGateway razorpayGateway;

	@Mock
	private PromotionService promotionService;

	@Mock
	private OrderConfirmationNotifier orderConfirmationNotifier;

	@InjectMocks
	private PaymentService paymentService;

	private User user;

	@BeforeEach
	void setUp() {
		user = org.mockito.Mockito.mock(User.class);
		when(user.getId()).thenReturn(7L);
		when(userRepository.findFirstByEmailIgnoreCase("buyer@example.test"))
				.thenReturn(Optional.of(user));
	}

	@Test
	void createsProviderOrderUsingLockedCartPricesAndReservesStock() {
		Product product = org.mockito.Mockito.mock(Product.class);
		when(product.getId()).thenReturn(11L);
		when(product.getName()).thenReturn("Desk Lamp");
		when(product.getPrice()).thenReturn(new BigDecimal("10.25"));
		when(product.getAvailableStockQuantity()).thenReturn(4);
		CartItem item = org.mockito.Mockito.mock(CartItem.class);
		when(item.getProduct()).thenReturn(product);
		when(item.getQuantity()).thenReturn(2);
		Cart cart = new Cart(user);
		cart.addItem(item);

		when(cartRepository.findForUpdateByUserId(7L)).thenReturn(Optional.of(cart));
		when(productRepository.findAllByIdInForUpdate(List.of(11L))).thenReturn(List.of(product));
		when(razorpayGateway.createOrder(2050L, "INR"))
				.thenReturn(new RazorpayGateway.RazorpayOrder("order_test_1", 2050L, "INR"));
		when(razorpayGateway.getKeyId()).thenReturn("rzp_test_public");

		CreatePaymentOrderResponse response = paymentService.createOrder("buyer@example.test");

		assertEquals("order_test_1", response.orderId());
		assertEquals(2050L, response.amount());
		assertEquals("INR", response.currency());
		assertEquals("rzp_test_public", response.keyId());
		verify(razorpayGateway).createOrder(2050L, "INR");
		verify(product).reserveStock(2);
		assertTrue(cart.isCheckoutPending());
	}

	@Test
	void rejectsAnEmptyCartBeforeCallingThePaymentProvider() {
		Cart cart = new Cart(user);
		when(cartRepository.findForUpdateByUserId(7L)).thenReturn(Optional.of(cart));

		assertThrows(
				com.ECommerce.App.common.exception.ResourceConflictException.class,
				() -> paymentService.createOrder("buyer@example.test"));

		verify(razorpayGateway, never()).createOrder(anyLong(), any());
		verify(promotionService, never()).reserveForCheckout(any(), any(), anyLong());
	}

	@Test
	void rejectsInvalidCartQuantitiesBeforeCreatingAProviderOrder() {
		Product product = org.mockito.Mockito.mock(Product.class);
		when(product.getId()).thenReturn(11L);
		when(product.getName()).thenReturn("Desk Lamp");
		CartItem item = org.mockito.Mockito.mock(CartItem.class);
		when(item.getProduct()).thenReturn(product);
		when(item.getQuantity()).thenReturn(0);
		Cart cart = new Cart(user);
		cart.addItem(item);

		when(cartRepository.findForUpdateByUserId(7L)).thenReturn(Optional.of(cart));
		when(productRepository.findAllByIdInForUpdate(List.of(11L))).thenReturn(List.of(product));

		assertThrows(
				com.ECommerce.App.common.exception.ResourceConflictException.class,
				() -> paymentService.createOrder("buyer@example.test"));

		verify(razorpayGateway, never()).createOrder(anyLong(), any());
	}

	@Test
	void rejectsInsufficientStockBeforeCreatingAProviderOrder() {
		Product product = org.mockito.Mockito.mock(Product.class);
		when(product.getId()).thenReturn(11L);
		when(product.getName()).thenReturn("Desk Lamp");
		when(product.getAvailableStockQuantity()).thenReturn(1);
		CartItem item = org.mockito.Mockito.mock(CartItem.class);
		when(item.getProduct()).thenReturn(product);
		when(item.getQuantity()).thenReturn(2);
		Cart cart = new Cart(user);
		cart.addItem(item);

		when(cartRepository.findForUpdateByUserId(7L)).thenReturn(Optional.of(cart));
		when(productRepository.findAllByIdInForUpdate(List.of(11L))).thenReturn(List.of(product));

		assertThrows(
				com.ECommerce.App.common.exception.ResourceConflictException.class,
				() -> paymentService.createOrder("buyer@example.test"));

		verify(razorpayGateway, never()).createOrder(anyLong(), any());
		verify(product, never()).reserveStock(anyInt());
	}

	@Test
	void reusesThePendingProviderOrderWhenCheckoutCreationIsRetried() {
		Cart cart = new Cart(user);
		cart.setCheckoutPending(true);
		CustomerOrder order = new CustomerOrder(user, "order_test_existing", 2050L, "INR");
		when(cartRepository.findForUpdateByUserId(7L)).thenReturn(Optional.of(cart));
		when(orderRepository.findFirstByUser_IdAndStatusOrderByCreatedAtDesc(7L, OrderStatus.PENDING))
				.thenReturn(Optional.of(order));
		when(razorpayGateway.getKeyId()).thenReturn("rzp_test_public");

		CreatePaymentOrderResponse response = paymentService.createOrder("buyer@example.test");

		assertEquals("order_test_existing", response.orderId());
		assertEquals(2050L, response.amount());
		verify(razorpayGateway, never()).createOrder(anyLong(), any());
		verify(productRepository, never()).findAllByIdInForUpdate(anyList());
	}

	@Test
	void appliesServerValidatedPromotionBeforeCreatingProviderOrder() {
		Product product = org.mockito.Mockito.mock(Product.class);
		when(product.getId()).thenReturn(11L);
		when(product.getName()).thenReturn("Desk Lamp");
		when(product.getPrice()).thenReturn(new BigDecimal("10.25"));
		when(product.getAvailableStockQuantity()).thenReturn(4);
		CartItem item = org.mockito.Mockito.mock(CartItem.class);
		when(item.getProduct()).thenReturn(product);
		when(item.getQuantity()).thenReturn(2);
		Cart cart = new Cart(user);
		cart.addItem(item);

		when(cartRepository.findForUpdateByUserId(7L)).thenReturn(Optional.of(cart));
		when(productRepository.findAllByIdInForUpdate(List.of(11L))).thenReturn(List.of(product));
		when(promotionService.reserveForCheckout("SAVE20", "buyer@example.test", 2050L))
				.thenReturn(new PromotionReservation(9L, "SAVE20", 410L));
		when(razorpayGateway.createOrder(1640L, "INR"))
				.thenReturn(new RazorpayGateway.RazorpayOrder("order_discounted", 1640L, "INR"));
		when(razorpayGateway.getKeyId()).thenReturn("rzp_test_public");

		CreatePaymentOrderResponse response = paymentService.createOrder("buyer@example.test", "SAVE20");

		assertEquals(1640L, response.amount());
		org.mockito.ArgumentCaptor<CustomerOrder> capturedOrder =
				org.mockito.ArgumentCaptor.forClass(CustomerOrder.class);
		verify(orderRepository).save(capturedOrder.capture());
		assertEquals(2050L, capturedOrder.getValue().getSubtotalPaise());
		assertEquals(410L, capturedOrder.getValue().getDiscountPaise());
		assertEquals("SAVE20", capturedOrder.getValue().getPromotionCode());
		verify(promotionService).reserveForCheckout("SAVE20", "buyer@example.test", 2050L);
		verify(razorpayGateway).createOrder(1640L, "INR");
	}

	@Test
	void rejectsInvalidSignatureWithoutFetchingOrApplyingPayment() {
		CustomerOrder order = org.mockito.Mockito.mock(CustomerOrder.class);
		when(order.getStatus()).thenReturn(OrderStatus.PENDING);
		Cart cart = new Cart(user);
		when(orderRepository.findFirstByRazorpayOrderIdAndUser_Id("order_test_1", 7L))
				.thenReturn(Optional.of(order));
		when(cartRepository.findForUpdateByUserId(7L)).thenReturn(Optional.of(cart));
		when(orderRepository.findForUpdateByRazorpayOrderIdAndUserId("order_test_1", 7L))
				.thenReturn(Optional.of(order));
		when(razorpayGateway.verifyPaymentSignature("order_test_1", "pay_test_1", "bad-signature"))
				.thenReturn(false);

		assertThrows(
				InvalidPaymentSignatureException.class,
				() -> paymentService.verifyPayment(
						"buyer@example.test",
						new VerifyPaymentRequest("order_test_1", "pay_test_1", "bad-signature")));

		verify(razorpayGateway, never()).fetchPayment(any());
		verify(paymentRepository, never()).save(any());
		verify(productRepository, never()).findAllByIdInForUpdate(anyList());
	}

	@Test
	void verifiedPaymentMarksOrderPaidConsumesStockAndClearsCart() {
		Product product = org.mockito.Mockito.mock(Product.class);
		when(product.getId()).thenReturn(11L);
		Cart cart = new Cart(user);
		cart.addItem(new CartItem(cart, product, 2));
		CustomerOrderItem orderItem = org.mockito.Mockito.mock(CustomerOrderItem.class);
		when(orderItem.getProduct()).thenReturn(product);
		when(orderItem.getQuantity()).thenReturn(2);
		CustomerOrder order = new CustomerOrder(user, "order_test_1", 2050L, "INR");
		order.addItem(orderItem);
		when(orderRepository.findFirstByRazorpayOrderIdAndUser_Id("order_test_1", 7L))
				.thenReturn(Optional.of(order));
		when(cartRepository.findForUpdateByUserId(7L)).thenReturn(Optional.of(cart));
		when(orderRepository.findForUpdateByRazorpayOrderIdAndUserId("order_test_1", 7L))
				.thenReturn(Optional.of(order));
		when(razorpayGateway.verifyPaymentSignature("order_test_1", "pay_test_1", "signature"))
				.thenReturn(true);
		when(razorpayGateway.fetchPayment("pay_test_1"))
				.thenReturn(new RazorpayGateway.RazorpayPayment(
						"pay_test_1", "order_test_1", 2050L, "INR", "captured"));
		when(productRepository.findAllByIdInForUpdate(List.of(11L))).thenReturn(List.of(product));

		PaymentResultResponse result = paymentService.verifyPayment(
				"buyer@example.test",
				new VerifyPaymentRequest("order_test_1", "pay_test_1", "signature"));

		assertTrue(result.verified());
		assertEquals(OrderStatus.PAID, result.status());
		assertTrue(cart.getItems().isEmpty());
		assertFalse(cart.isCheckoutPending());
		assertEquals("pay_test_1", result.order().payment().razorpayPaymentId());
		assertEquals(2050L, result.order().payment().amountPaise());
		verify(product).consumeReservedStock(2);
		verify(orderConfirmationNotifier).sendConfirmation(any(CustomerOrder.class), any(CustomerPayment.class));
		verify(paymentRepository).save(argThat(payment ->
				payment.getCustomerOrder() == order
						&& payment.getRazorpayPaymentId().equals("pay_test_1")
						&& payment.getAmountPaise() == 2050L));
	}

	@Test
	void doesNotMarkAnAuthorizedButUncapturedPaymentAsPaid() {
		CustomerOrder order = org.mockito.Mockito.mock(CustomerOrder.class);
		when(order.getStatus()).thenReturn(OrderStatus.PENDING);
		when(order.getRazorpayOrderId()).thenReturn("order_test_1");
		when(order.getAmountPaise()).thenReturn(2050L);
		when(order.getCurrency()).thenReturn("INR");
		Cart cart = new Cart(user);
		when(orderRepository.findFirstByRazorpayOrderIdAndUser_Id("order_test_1", 7L))
				.thenReturn(Optional.of(order));
		when(cartRepository.findForUpdateByUserId(7L)).thenReturn(Optional.of(cart));
		when(orderRepository.findForUpdateByRazorpayOrderIdAndUserId("order_test_1", 7L))
				.thenReturn(Optional.of(order));
		when(razorpayGateway.verifyPaymentSignature("order_test_1", "pay_test_1", "signature"))
				.thenReturn(true);
		when(razorpayGateway.fetchPayment("pay_test_1"))
				.thenReturn(new RazorpayGateway.RazorpayPayment(
						"pay_test_1", "order_test_1", 2050L, "INR", "authorized"));

		assertThrows(
				com.ECommerce.App.common.exception.ResourceConflictException.class,
				() -> paymentService.verifyPayment(
						"buyer@example.test",
						new VerifyPaymentRequest("order_test_1", "pay_test_1", "signature")));

		verify(order, never()).markPaid();
		verify(paymentRepository, never()).save(any());
		verify(productRepository, never()).findAllByIdInForUpdate(anyList());
	}

	@Test
	void duplicateVerificationOfTheSameCapturedPaymentIsIdempotent() {
		CustomerOrder order = new CustomerOrder(user, "order_test_1", 2050L, "INR");
		order.markPaid();
		CustomerPayment payment = new CustomerPayment(order, "pay_test_1", 2050L, "INR");
		Cart cart = new Cart(user);
		when(orderRepository.findFirstByRazorpayOrderIdAndUser_Id("order_test_1", 7L))
				.thenReturn(Optional.of(order));
		when(cartRepository.findForUpdateByUserId(7L)).thenReturn(Optional.of(cart));
		when(orderRepository.findForUpdateByRazorpayOrderIdAndUserId("order_test_1", 7L))
				.thenReturn(Optional.of(order));
		when(paymentRepository.findFirstByCustomerOrder_Id(order.getId()))
				.thenReturn(Optional.of(payment));

		PaymentResultResponse result = paymentService.verifyPayment(
				"buyer@example.test",
				new VerifyPaymentRequest("order_test_1", "pay_test_1", "signature"));

		assertTrue(result.verified());
		assertEquals(OrderStatus.PAID, result.status());
		assertEquals("pay_test_1", result.order().payment().razorpayPaymentId());
		verify(razorpayGateway, never()).verifyPaymentSignature(any(), any(), any());
		verify(razorpayGateway, never()).fetchPayment(any());
		verify(paymentRepository, never()).save(any());
		verify(orderConfirmationNotifier, never()).sendConfirmation(any(), any());
	}

	@Test
	void neverLooksUpAnotherUsersPaymentOrder() {
		when(orderRepository.findFirstByRazorpayOrderIdAndUser_Id("someone_elses_order", 7L))
				.thenReturn(Optional.empty());

		assertThrows(
				ResourceNotFoundException.class,
				() -> paymentService.verifyPayment(
						"buyer@example.test",
						new VerifyPaymentRequest("someone_elses_order", "pay_test_1", "signature")));

		verify(cartRepository, never()).findForUpdateByUserId(7L);
	}

	@Test
	void doesNotReleaseReservedStockWhenProviderReportsOrderPaid() {
		CustomerOrder order = org.mockito.Mockito.mock(CustomerOrder.class);
		when(order.getStatus()).thenReturn(OrderStatus.PENDING);
		when(order.getRazorpayOrderId()).thenReturn("order_test_1");
		Cart cart = new Cart(user);
		when(orderRepository.findFirstByRazorpayOrderIdAndUser_Id("order_test_1", 7L))
				.thenReturn(Optional.of(order));
		when(cartRepository.findForUpdateByUserId(7L)).thenReturn(Optional.of(cart));
		when(orderRepository.findForUpdateByRazorpayOrderIdAndUserId("order_test_1", 7L))
				.thenReturn(Optional.of(order));
		when(razorpayGateway.fetchOrderStatus("order_test_1")).thenReturn("paid");

		assertThrows(
				com.ECommerce.App.common.exception.ResourceConflictException.class,
				() -> paymentService.cancelOrder(
						"buyer@example.test",
						"order_test_1",
						com.ECommerce.App.modules.payment.dto.CancelPaymentRequest.CancellationReason.CANCELLED,
						null));

		verify(productRepository, never()).findAllByIdInForUpdate(anyList());
		verify(order, never()).markCancelled();
	}

	@Test
	void doesNotReleaseReservedStockForUnconfirmedFailedPayment() {
		CustomerOrder order = org.mockito.Mockito.mock(CustomerOrder.class);
		when(order.getStatus()).thenReturn(OrderStatus.PENDING);
		when(order.getRazorpayOrderId()).thenReturn("order_test_1");
		Cart cart = new Cart(user);
		when(orderRepository.findFirstByRazorpayOrderIdAndUser_Id("order_test_1", 7L))
				.thenReturn(Optional.of(order));
		when(cartRepository.findForUpdateByUserId(7L)).thenReturn(Optional.of(cart));
		when(orderRepository.findForUpdateByRazorpayOrderIdAndUserId("order_test_1", 7L))
				.thenReturn(Optional.of(order));
		when(razorpayGateway.fetchOrderStatus("order_test_1")).thenReturn("attempted");
		when(razorpayGateway.fetchPayment("pay_test_1"))
				.thenReturn(new RazorpayGateway.RazorpayPayment(
						"pay_test_1", "order_test_1", 1000L, "INR", "authorized"));

		assertThrows(
				com.ECommerce.App.common.exception.ResourceConflictException.class,
				() -> paymentService.cancelOrder(
						"buyer@example.test",
						"order_test_1",
						com.ECommerce.App.modules.payment.dto.CancelPaymentRequest.CancellationReason.FAILED,
						"pay_test_1"));

		verify(productRepository, never()).findAllByIdInForUpdate(anyList());
		verify(order, never()).markFailed();
	}

	@Test
	void releasesReservedStockWhenUserCancelsAnAttemptedUnpaidCheckout() {
		Product product = org.mockito.Mockito.mock(Product.class);
		when(product.getId()).thenReturn(11L);
		CustomerOrderItem orderItem = org.mockito.Mockito.mock(CustomerOrderItem.class);
		when(orderItem.getProduct()).thenReturn(product);
		when(orderItem.getQuantity()).thenReturn(2);
		CustomerOrder order = new CustomerOrder(user, "order_test_attempted", 2050L, "INR");
		order.addItem(orderItem);
		Cart cart = new Cart(user);
		cart.setCheckoutPending(true);
		when(orderRepository.findFirstByRazorpayOrderIdAndUser_Id("order_test_attempted", 7L))
				.thenReturn(Optional.of(order));
		when(cartRepository.findForUpdateByUserId(7L)).thenReturn(Optional.of(cart));
		when(orderRepository.findForUpdateByRazorpayOrderIdAndUserId("order_test_attempted", 7L))
				.thenReturn(Optional.of(order));
		when(razorpayGateway.fetchOrderStatus("order_test_attempted")).thenReturn("attempted");
		when(productRepository.findAllByIdInForUpdate(List.of(11L))).thenReturn(List.of(product));

		PaymentResultResponse result = paymentService.cancelOrder(
				"buyer@example.test",
				"order_test_attempted",
				com.ECommerce.App.modules.payment.dto.CancelPaymentRequest.CancellationReason.CANCELLED,
				null);

		assertFalse(result.verified());
		assertEquals(OrderStatus.CANCELLED, result.status());
		assertFalse(cart.isCheckoutPending());
		verify(product).releaseReservedStock(2);
	}
}
