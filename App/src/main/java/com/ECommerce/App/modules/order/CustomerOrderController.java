package com.ECommerce.App.modules.order;

import com.ECommerce.App.modules.order.dto.CheckoutOrderRequest;
import com.ECommerce.App.modules.order.dto.CustomerOrderPageResponse;
import com.ECommerce.App.modules.order.dto.CustomerOrderResponse;
import com.ECommerce.App.modules.payment.PaymentService;
import com.ECommerce.App.modules.payment.dto.CreatePaymentOrderResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
@Validated
public class CustomerOrderController {

	private final CustomerOrderService orderService;
	private final PaymentService paymentService;

	public CustomerOrderController(CustomerOrderService orderService, PaymentService paymentService) {
		this.orderService = orderService;
		this.paymentService = paymentService;
	}

	@GetMapping
	public CustomerOrderPageResponse myOrders(
			Authentication authentication,
			@Min(0) @RequestParam(defaultValue = "0") int page,
			@Min(1) @Max(100) @RequestParam(defaultValue = "20") int size) {
		return orderService.findMyOrders(authentication.getName(), page, size);
	}

	@GetMapping("/{orderId}")
	public CustomerOrderResponse myOrder(
			Authentication authentication,
			@PathVariable Long orderId) {
		return orderService.findMyOrder(authentication.getName(), orderId);
	}

	@PostMapping("/checkout")
	public CreatePaymentOrderResponse checkout(
			Authentication authentication,
			@Valid @RequestBody CheckoutOrderRequest request) {
		return paymentService.createOrder(
				authentication.getName(),
				request.promotionCode(),
				request.addressId());
	}
}
