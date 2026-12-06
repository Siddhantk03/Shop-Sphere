package com.ECommerce.App.modules.order;

import com.ECommerce.App.common.exception.ResourceNotFoundException;
import com.ECommerce.App.modules.order.dto.CustomerOrderPageResponse;
import com.ECommerce.App.modules.order.dto.CustomerOrderResponse;
import com.ECommerce.App.modules.order.dto.CustomerOrderSummaryResponse;
import com.ECommerce.App.modules.payment.CustomerPayment;
import com.ECommerce.App.modules.payment.CustomerPaymentRepository;
import com.ECommerce.App.modules.user.User;
import com.ECommerce.App.modules.user.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CustomerOrderService {

	private final CustomerOrderRepository orderRepository;
	private final CustomerPaymentRepository paymentRepository;
	private final UserRepository userRepository;

	public CustomerOrderService(
			CustomerOrderRepository orderRepository,
			CustomerPaymentRepository paymentRepository,
			UserRepository userRepository) {
		this.orderRepository = orderRepository;
		this.paymentRepository = paymentRepository;
		this.userRepository = userRepository;
	}

	public CustomerOrderPageResponse findMyOrders(String email, int page, int size) {
		User user = findUser(email);
		var orders = orderRepository.findAllByUser_IdOrderByCreatedAtDesc(
				user.getId(),
				PageRequest.of(page, size))
				.map(CustomerOrderSummaryResponse::from);
		return CustomerOrderPageResponse.from(orders);
	}

	public CustomerOrderResponse findMyOrder(String email, Long orderId) {
		User user = findUser(email);
		CustomerOrder order = orderRepository.findOrderWithItemsForUser(orderId, user.getId())
				.orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
		CustomerPayment payment = order.getId() == null
				? null
				: paymentRepository.findFirstByCustomerOrder_Id(order.getId()).orElse(null);
		return CustomerOrderResponse.from(order, payment);
	}

	private User findUser(String email) {
		return userRepository.findFirstByEmailIgnoreCase(email)
				.orElseThrow(() -> new ResourceNotFoundException("User", email));
	}
}
