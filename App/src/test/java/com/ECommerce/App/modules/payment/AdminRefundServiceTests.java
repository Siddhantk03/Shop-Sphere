package com.ECommerce.App.modules.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.ECommerce.App.modules.order.CustomerOrder;
import com.ECommerce.App.modules.order.CustomerOrderRepository;
import com.ECommerce.App.modules.order.OrderStatus;
import com.ECommerce.App.modules.user.User;
import com.ECommerce.App.modules.user.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminRefundServiceTests {

	@Mock
	private CustomerOrderRepository orderRepository;
	@Mock
	private CustomerPaymentRepository paymentRepository;
	@Mock
	private PaymentRefundRepository refundRepository;
	@Mock
	private UserRepository userRepository;
	@Mock
	private RazorpayGateway razorpayGateway;

	@InjectMocks
	private AdminRefundService refundService;

	private CustomerOrder order;
	private CustomerPayment payment;
	private User admin;
	private PaymentRefund requestedRefund;

	@BeforeEach
	void setUp() {
		order = mock(CustomerOrder.class);
		when(order.getId()).thenReturn(1L);
		when(order.getStatus()).thenReturn(OrderStatus.PAID);
		payment = new CustomerPayment(order, "pay_test", 5_000, "INR");
		admin = new User("admin@example.test", null, "hash");
		when(orderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(order));
		when(paymentRepository.findByOrderIdForUpdate(1L))
				.thenReturn(Optional.of(payment), Optional.of(payment));
		when(userRepository.findFirstByEmailIgnoreCase("admin@example.test")).thenReturn(Optional.of(admin));
		when(refundRepository.findFirstByIdempotencyKey("00000000-0000-0000-0000-000000000001"))
				.thenReturn(Optional.empty());
		when(refundRepository.sumReservedAmountByPaymentId(null, RefundStatus.FAILED)).thenReturn(0L);
		when(refundRepository.saveAndFlush(any(PaymentRefund.class)))
				.thenAnswer(invocation -> {
					requestedRefund = invocation.<PaymentRefund>getArgument(0);
					return requestedRefund;
				});
		when(paymentRepository.sumRefundedAmount(null, RefundStatus.PROCESSED)).thenReturn(0L, 5_000L);
		when(refundRepository.findById(2L)).thenAnswer(invocation -> Optional.of(requestedRefund));
	}

	@Test
	void paymentIsNotMarkedRefundedUntilProviderConfirmsProcessing() {
		when(razorpayGateway.createRefund("pay_test", 5_000, "00000000-0000-0000-0000-000000000001"))
				.thenReturn(new RazorpayGateway.RazorpayRefund("rfnd_test", "pay_test", 5_000, "pending"));
		when(razorpayGateway.fetchRefund("rfnd_test"))
				.thenReturn(new RazorpayGateway.RazorpayRefund("rfnd_test", "pay_test", 5_000, "processed"));

		var requested = refundService.requestRefund(
				1L, 5_000, "00000000-0000-0000-0000-000000000001", "admin@example.test");
		assertEquals(RefundStatus.PENDING, requested.status());
		assertEquals(PaymentStatus.CAPTURED, payment.getStatus());

		var refreshed = refundService.refreshRefund(2L);
		assertEquals(RefundStatus.PROCESSED, refreshed.status());
		assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
		assertEquals(OrderStatus.PAID, order.getStatus());
	}
}
