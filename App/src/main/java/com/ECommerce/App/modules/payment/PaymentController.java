package com.ECommerce.App.modules.payment;

import com.ECommerce.App.modules.payment.dto.CancelPaymentRequest;
import com.ECommerce.App.modules.payment.dto.CreatePaymentOrderResponse;
import com.ECommerce.App.modules.payment.dto.CreatePaymentOrderRequest;
import com.ECommerce.App.modules.payment.dto.PaymentConfigurationResponse;
import com.ECommerce.App.modules.payment.dto.PaymentResultResponse;
import com.ECommerce.App.modules.payment.dto.VerifyPaymentRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping({"/api/payments", "/api/payment"})
public class PaymentController {

	private final PaymentService paymentService;

	public PaymentController(PaymentService paymentService) {
		this.paymentService = paymentService;
	}

	@GetMapping("/config")
	public PaymentConfigurationResponse getConfiguration() {
		return new PaymentConfigurationResponse(paymentService.getKeyId());
	}

	@PostMapping({"/orders", "/create-order"})
	public CreatePaymentOrderResponse createOrder(
			Authentication authentication,
			@Valid @RequestBody(required = false) CreatePaymentOrderRequest request) {
		return paymentService.createOrder(
				authentication.getName(),
				request == null ? null : request.promotionCode(),
				request == null ? null : request.addressId());
	}

	@PostMapping("/verify")
	public PaymentResultResponse verifyPayment(
			Authentication authentication,
			@Valid @RequestBody VerifyPaymentRequest request) {
		return paymentService.verifyPayment(authentication.getName(), request);
	}

	@PostMapping("/orders/{orderId}/cancel")
	public PaymentResultResponse cancelOrder(
			Authentication authentication,
			@PathVariable String orderId,
			@Valid @RequestBody CancelPaymentRequest request) {
		return paymentService.cancelOrder(
				authentication.getName(),
				orderId,
				request.reason(),
				request.paymentId());
	}
}
