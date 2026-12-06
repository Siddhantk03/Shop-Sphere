package com.ECommerce.App.modules.order.dto;

import com.ECommerce.App.modules.address.AddressType;
import com.ECommerce.App.modules.order.CustomerOrder;
import com.ECommerce.App.modules.order.FulfillmentStatus;
import com.ECommerce.App.modules.order.OrderStatus;
import com.ECommerce.App.modules.payment.CustomerPayment;
import com.ECommerce.App.modules.payment.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record CustomerOrderResponse(
		Long id,
		String razorpayOrderId,
		long subtotalPaise,
		long discountPaise,
		long amountPaise,
		String currency,
		String promotionCode,
		OrderStatus paymentStatus,
		FulfillmentStatus fulfillmentStatus,
		Instant fulfillmentUpdatedAt,
		Instant createdAt,
		CustomerInfo customer,
		PaymentDetails payment,
		ShippingAddress shippingAddress,
		List<Item> items) {

	public static CustomerOrderResponse from(CustomerOrder order) {
		return from(order, null);
	}

	public static CustomerOrderResponse from(CustomerOrder order, CustomerPayment payment) {
		CustomerInfo customerInfo = order.getUser() == null
				? null
				: new CustomerInfo(
						order.getUser().getId(),
						order.getUser().getEmail(),
						order.getUser().getPhoneNumber());
		PaymentDetails paymentDetails = payment == null
				? null
				: new PaymentDetails(
						order.getRazorpayOrderId(),
						payment.getRazorpayPaymentId(),
						payment.getStatus(),
						payment.getAmountPaise(),
						payment.getCurrency(),
						payment.getVerifiedAt());
		ShippingAddress shipping = order.getShippingFullName() == null
				? null
				: new ShippingAddress(
						order.getShippingFullName(),
						order.getShippingPhoneNumber(),
						order.getShippingPincode(),
						order.getShippingAddressLine1(),
						order.getShippingAddressLine2(),
						order.getShippingCity(),
						order.getShippingState(),
						order.getShippingAddressType());
		return new CustomerOrderResponse(
				order.getId(),
				order.getRazorpayOrderId(),
				order.getSubtotalPaise(),
				order.getDiscountPaise(),
				order.getAmountPaise(),
				order.getCurrency(),
				order.getPromotionCode(),
				order.getStatus(),
				order.getFulfillmentStatus(),
				order.getFulfillmentUpdatedAt(),
				order.getCreatedAt(),
				customerInfo,
				paymentDetails,
				shipping,
				order.getItems().stream()
						.map(item -> new Item(
								item.getProduct().getId(),
								item.getProductName(),
								item.getQuantity(),
								item.getUnitPrice(),
								item.getLineTotal()))
						.toList());
	}

	public record CustomerInfo(
			Long userId,
			String email,
			String phoneNumber) {
	}

	public record PaymentDetails(
			String razorpayOrderId,
			String razorpayPaymentId,
			PaymentStatus status,
			long amountPaise,
			String currency,
			Instant verifiedAt) {
	}

	public record ShippingAddress(
			String fullName,
			String phoneNumber,
			String pincode,
			String addressLine1,
			String addressLine2,
			String city,
			String state,
			AddressType addressType) {
	}

	public record Item(
			Long productId,
			String productName,
			int quantity,
			BigDecimal unitPrice,
			BigDecimal lineTotal) {
	}
}
