package com.ECommerce.App.modules.payment;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentRefundRepository extends JpaRepository<PaymentRefund, Long> {

	Optional<PaymentRefund> findFirstByIdempotencyKey(String idempotencyKey);

	java.util.List<PaymentRefund> findAllByPayment_IdOrderByRequestedAtDesc(Long paymentId);

	@Query("select coalesce(sum(refund.amountPaise), 0) from PaymentRefund refund "
			+ "where refund.payment.id = :paymentId and refund.status <> :failed")
	long sumReservedAmountByPaymentId(
			@Param("paymentId") Long paymentId,
			@Param("failed") RefundStatus failed);
}
