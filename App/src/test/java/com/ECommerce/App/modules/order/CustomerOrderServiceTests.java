package com.ECommerce.App.modules.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ECommerce.App.common.exception.ResourceNotFoundException;
import com.ECommerce.App.modules.payment.CustomerPayment;
import com.ECommerce.App.modules.payment.CustomerPaymentRepository;
import com.ECommerce.App.modules.product.Product;
import com.ECommerce.App.modules.user.User;
import com.ECommerce.App.modules.user.UserRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CustomerOrderServiceTests {

	@Mock
	private CustomerOrderRepository orderRepository;

	@Mock
	private CustomerPaymentRepository paymentRepository;

	@Mock
	private UserRepository userRepository;

	@InjectMocks
	private CustomerOrderService orderService;

	private User user;

	@BeforeEach
	void setUp() {
		user = org.mockito.Mockito.mock(User.class);
		when(user.getId()).thenReturn(7L);
		when(userRepository.findFirstByEmailIgnoreCase("buyer@example.test"))
				.thenReturn(Optional.of(user));
	}

	@Test
	void looksUpOrderDetailsOnlyForTheAuthenticatedCustomer() {
		when(orderRepository.findOrderWithItemsForUser(42L, 7L)).thenReturn(Optional.empty());

		assertThrows(
				ResourceNotFoundException.class,
				() -> orderService.findMyOrder("buyer@example.test", 42L));

		verify(orderRepository).findOrderWithItemsForUser(42L, 7L);
	}

	@Test
	void returnsOnlyTheAuthenticatedCustomersPagedOrderHistory() {
		CustomerOrder order = new CustomerOrder(user, "provider_order_private", 2000L, "INR");
		when(orderRepository.findAllByUser_IdOrderByCreatedAtDesc(7L, PageRequest.of(0, 20)))
				.thenReturn(new PageImpl<>(List.of(order), PageRequest.of(0, 20), 1));

		var response = orderService.findMyOrders("buyer@example.test", 0, 20);

		assertEquals(1, response.totalElements());
		assertEquals(order.getAmountPaise(), response.items().get(0).amountPaise());
		verify(orderRepository).findAllByUser_IdOrderByCreatedAtDesc(7L, PageRequest.of(0, 20));
	}

	@Test
	void returnsAResponseDtoForAnOrderOwnedByTheAuthenticatedCustomer() {
		Product product = org.mockito.Mockito.mock(Product.class);
		when(product.getId()).thenReturn(11L);
		when(product.getName()).thenReturn("Desk Lamp");
		when(product.getPrice()).thenReturn(new BigDecimal("10.00"));
		CustomerOrder order = new CustomerOrder(user, "provider_order_private", 2000L, "INR");
		order.addItem(new CustomerOrderItem(order, product, 2));
		when(orderRepository.findOrderWithItemsForUser(42L, 7L)).thenReturn(Optional.of(order));

		var response = orderService.findMyOrder("buyer@example.test", 42L);

		assertEquals(1, response.items().size());
		assertEquals(11L, response.items().get(0).productId());
		assertEquals("Desk Lamp", response.items().get(0).productName());
		assertEquals(2, response.items().get(0).quantity());
	}

	@Test
	void includesPaymentAndCustomerDetailsWhenOrderHasCapturedPayment() {
		Product product = org.mockito.Mockito.mock(Product.class);
		when(product.getId()).thenReturn(11L);
		when(product.getName()).thenReturn("Desk Lamp");
		when(product.getPrice()).thenReturn(new BigDecimal("10.00"));
		when(user.getEmail()).thenReturn("buyer@example.test");
		CustomerOrder order = new CustomerOrder(user, "order_paid_1", 2000L, "INR");
		ReflectionTestUtils.setField(order, "id", 42L);
		order.markPaid();
		order.addItem(new CustomerOrderItem(order, product, 2));
		CustomerPayment payment = new CustomerPayment(order, "pay_paid_1", 2000L, "INR");
		when(orderRepository.findOrderWithItemsForUser(42L, 7L)).thenReturn(Optional.of(order));
		when(paymentRepository.findFirstByCustomerOrder_Id(42L)).thenReturn(Optional.of(payment));

		var response = orderService.findMyOrder("buyer@example.test", 42L);

		assertEquals("order_paid_1", response.razorpayOrderId());
		assertEquals("buyer@example.test", response.customer().email());
		assertEquals("pay_paid_1", response.payment().razorpayPaymentId());
		assertEquals(2000L, response.payment().amountPaise());
	}
}
