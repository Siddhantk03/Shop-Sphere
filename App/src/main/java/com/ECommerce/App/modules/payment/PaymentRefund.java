package com.ECommerce.App.modules.payment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;

@Entity
@Table(
		name = "payment_refunds",
		uniqueConstraints = {
				@UniqueConstraint(name = "uk_payment_refund_idempotency", columnNames = "idempotency_key"),
				@UniqueConstraint(name = "uk_payment_refund_provider_id", columnNames = "provider_refund_id")
		})
public class PaymentRefund {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "customer_payment_id", nullable = false)
	private CustomerPayment payment;

	@Column(name = "idempotency_key", nullable = false, length = 36)
	private String idempotencyKey;

	@Column(name = "provider_refund_id", length = 64)
	private String providerRefundId;

	@Column(nullable = false)
	private long amountPaise;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private RefundStatus status;

	@Column(nullable = false)
	private Long requestedByUserId;

	@Column(nullable = false, updatable = false)
	private Instant requestedAt;

	@Column(nullable = false)
	private Instant updatedAt;

	protected PaymentRefund() {
	}

	public PaymentRefund(CustomerPayment payment, String idempotencyKey, long amountPaise, Long requestedByUserId) {
		this.payment = payment;
		this.idempotencyKey = idempotencyKey;
		this.amountPaise = amountPaise;
		this.requestedByUserId = requestedByUserId;
		this.status = RefundStatus.REQUESTED;
		this.requestedAt = Instant.now();
		this.updatedAt = requestedAt;
	}

	public Long getId() { return id; }
	public CustomerPayment getPayment() { return payment; }
	public String getIdempotencyKey() { return idempotencyKey; }
	public String getProviderRefundId() { return providerRefundId; }
	public long getAmountPaise() { return amountPaise; }
	public RefundStatus getStatus() { return status; }
	public Long getRequestedByUserId() { return requestedByUserId; }
	public Instant getRequestedAt() { return requestedAt; }
	public Instant getUpdatedAt() { return updatedAt; }

	public void applyProviderResponse(RazorpayGateway.RazorpayRefund refund) {
		this.providerRefundId = refund.id();
		this.status = switch (refund.status().toLowerCase(java.util.Locale.ROOT)) {
			case "created", "pending" -> RefundStatus.PENDING;
			case "processed" -> RefundStatus.PROCESSED;
			case "failed" -> RefundStatus.FAILED;
			default -> throw new IllegalStateException("Razorpay returned an unrecognized refund status.");
		};
		this.updatedAt = Instant.now();
	}
}
