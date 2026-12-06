package com.ECommerce.App.modules.payment;

import com.ECommerce.App.common.exception.ResourceConflictException;
import com.ECommerce.App.common.exception.ResourceNotFoundException;
import com.ECommerce.App.modules.order.CustomerOrder;
import com.ECommerce.App.modules.order.CustomerOrderRepository;
import com.ECommerce.App.modules.order.OrderStatus;
import com.ECommerce.App.modules.payment.dto.RefundResponse;
import com.ECommerce.App.modules.user.User;
import com.ECommerce.App.modules.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AdminRefundService {

	private final CustomerOrderRepository orderRepository;
	private final CustomerPaymentRepository paymentRepository;
	private final PaymentRefundRepository refundRepository;
	private final UserRepository userRepository;
	private final RazorpayGateway razorpayGateway;

	public AdminRefundService(
			CustomerOrderRepository orderRepository,
			CustomerPaymentRepository paymentRepository,
			PaymentRefundRepository refundRepository,
			UserRepository userRepository,
			RazorpayGateway razorpayGateway) {
		this.orderRepository = orderRepository;
		this.paymentRepository = paymentRepository;
		this.refundRepository = refundRepository;
		this.userRepository = userRepository;
		this.razorpayGateway = razorpayGateway;
	}

	public RefundResponse requestRefund(Long orderId, long amountPaise, String idempotencyKey, String actorEmail) {
		CustomerOrder order = orderRepository.findByIdForUpdate(orderId)
				.orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
		PaymentRefund existing = refundRepository.findFirstByIdempotencyKey(idempotencyKey).orElse(null);
		if (existing != null) {
			if (!existing.getPayment().getCustomerOrder().getId().equals(orderId)) {
				throw new ResourceConflictException("This refund request key has already been used.");
			}
			return toResponse(existing);
		}
		if (order.getStatus() != OrderStatus.PAID) {
			throw new ResourceConflictException("Only paid orders can be refunded.");
		}
		CustomerPayment payment = paymentRepository.findByOrderIdForUpdate(orderId)
				.orElseThrow(() -> new IllegalStateException("A paid order must have a verified payment."));
		long alreadyRequested = refundRepository.sumReservedAmountByPaymentId(payment.getId(), RefundStatus.FAILED);
		if (amountPaise > payment.getAmountPaise() - alreadyRequested) {
			throw new ResourceConflictException("Refund amount exceeds the remaining captured payment.");
		}

		User actor = userRepository.findFirstByEmailIgnoreCase(actorEmail)
				.orElseThrow(() -> new ResourceNotFoundException("Admin", actorEmail));
		PaymentRefund refund = refundRepository.saveAndFlush(
				new PaymentRefund(payment, idempotencyKey, amountPaise, actor.getId()));
		RazorpayGateway.RazorpayRefund providerRefund = razorpayGateway.createRefund(
				payment.getRazorpayPaymentId(), amountPaise, idempotencyKey);
		verifyProviderRefund(providerRefund, payment, amountPaise);
		refund.applyProviderResponse(providerRefund);
		refreshPaymentStatus(payment);
		return toResponse(refund);
	}

	public RefundResponse refreshRefund(Long refundId) {
		PaymentRefund refund = refundRepository.findById(refundId)
				.orElseThrow(() -> new ResourceNotFoundException("Refund", refundId));
		if (refund.getStatus() == RefundStatus.FAILED || refund.getStatus() == RefundStatus.PROCESSED) {
			return toResponse(refund);
		}
		CustomerPayment payment = paymentRepository.findByOrderIdForUpdate(
				refund.getPayment().getCustomerOrder().getId())
				.orElseThrow(() -> new IllegalStateException("A refund must belong to a payment."));
		if (refund.getProviderRefundId() == null) {
			throw new ResourceConflictException("The provider has not assigned a refund reference yet.");
		}
		RazorpayGateway.RazorpayRefund providerRefund = razorpayGateway.fetchRefund(refund.getProviderRefundId());
		verifyProviderRefund(providerRefund, payment, refund.getAmountPaise());
		refund.applyProviderResponse(providerRefund);
		refreshPaymentStatus(payment);
		return toResponse(refund);
	}

	private void refreshPaymentStatus(CustomerPayment payment) {
		long processedAmount = paymentRepository.sumRefundedAmount(payment.getId(), RefundStatus.PROCESSED);
		payment.setRefundedAmount(processedAmount);
	}

	private void verifyProviderRefund(
			RazorpayGateway.RazorpayRefund refund,
			CustomerPayment payment,
			long expectedAmount) {
		if (!payment.getRazorpayPaymentId().equals(refund.paymentId())
				|| refund.amount() != expectedAmount
				|| refund.id() == null
				|| refund.id().isBlank()) {
			throw new ResourceConflictException("Razorpay returned refund details that do not match this order.");
		}
	}

	private RefundResponse toResponse(PaymentRefund refund) {
		return new RefundResponse(
				refund.getId(),
				refund.getPayment().getCustomerOrder().getId(),
				refund.getProviderRefundId(),
				refund.getAmountPaise(),
				refund.getStatus(),
				refund.getRequestedAt(),
				refund.getUpdatedAt());
	}
}
