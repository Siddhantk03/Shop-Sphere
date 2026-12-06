package com.ECommerce.App.modules.admin.dto;

import com.ECommerce.App.modules.payment.CustomerPayment;
import com.ECommerce.App.modules.payment.PaymentRefund;
import com.ECommerce.App.modules.payment.PaymentStatus;
import java.time.Instant;
import java.util.List;

public record AdminPaymentResponse(
		String providerPaymentId,
		long capturedAmountPaise,
		String currency,
		PaymentStatus status,
		Instant verifiedAt,
		List<Refund> refunds) {

	public static AdminPaymentResponse from(CustomerPayment payment, List<PaymentRefund> refunds) {
		return new AdminPaymentResponse(
				payment.getRazorpayPaymentId(),
				payment.getAmountPaise(),
				payment.getCurrency(),
				payment.getStatus(),
				payment.getVerifiedAt(),
				refunds.stream().map(Refund::from).toList());
	}

	public record Refund(
			Long id,
			String providerRefundId,
			long amountPaise,
			String status,
			Instant requestedAt,
			Instant updatedAt) {

		public static Refund from(PaymentRefund refund) {
			return new Refund(
					refund.getId(),
					refund.getProviderRefundId(),
					refund.getAmountPaise(),
					refund.getStatus().name(),
					refund.getRequestedAt(),
					refund.getUpdatedAt());
		}
	}
}
