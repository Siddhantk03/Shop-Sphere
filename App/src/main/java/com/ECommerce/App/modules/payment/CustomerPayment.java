package com.ECommerce.App.modules.payment;

import com.ECommerce.App.modules.order.CustomerOrder;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;

@Entity
@Table(
		name = "customer_payments",
		uniqueConstraints = {
				@UniqueConstraint(name = "uk_customer_payment_order", columnNames = "customer_order_id"),
				@UniqueConstraint(name = "uk_customer_payment_razorpay_id", columnNames = "razorpay_payment_id")
		})
public class CustomerPayment {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "customer_order_id", nullable = false)
	private CustomerOrder customerOrder;

	@Column(name = "razorpay_payment_id", nullable = false, length = 64)
	private String razorpayPaymentId;

	@Column(nullable = false)
	private long amountPaise;

	@Column(nullable = false, length = 3)
	private String currency;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private PaymentStatus status;

	@Column(nullable = false, updatable = false)
	private Instant verifiedAt;

	protected CustomerPayment() {
	}

	public CustomerPayment(
			CustomerOrder customerOrder,
			String razorpayPaymentId,
			long amountPaise,
			String currency) {
		this.customerOrder = customerOrder;
		this.razorpayPaymentId = razorpayPaymentId;
		this.amountPaise = amountPaise;
		this.currency = currency;
		this.status = PaymentStatus.CAPTURED;
		this.verifiedAt = Instant.now();
	}

	public Long getId() {
		return id;
	}

	public CustomerOrder getCustomerOrder() {
		return customerOrder;
	}

	public String getRazorpayPaymentId() {
		return razorpayPaymentId;
	}

	public long getAmountPaise() {
		return amountPaise;
	}

	public String getCurrency() {
		return currency;
	}

	public PaymentStatus getStatus() {
		return status;
	}

	public Instant getVerifiedAt() {
		return verifiedAt;
	}

	public void setRefundedAmount(long refundedAmountPaise) {
		if (refundedAmountPaise < 0 || refundedAmountPaise > amountPaise) {
			throw new IllegalArgumentException("Refunded amount is outside the captured payment amount.");
		}
		if (refundedAmountPaise == amountPaise) status = PaymentStatus.REFUNDED;
		else if (refundedAmountPaise > 0) status = PaymentStatus.PARTIALLY_REFUNDED;
		else status = PaymentStatus.CAPTURED;
	}
}
