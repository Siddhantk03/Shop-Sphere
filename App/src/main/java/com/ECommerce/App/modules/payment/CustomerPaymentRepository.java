package com.ECommerce.App.modules.payment;

import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerPaymentRepository extends JpaRepository<CustomerPayment, Long> {

	boolean existsByRazorpayPaymentId(String razorpayPaymentId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select payment from CustomerPayment payment where payment.customerOrder.id = :orderId")
	Optional<CustomerPayment> findByOrderIdForUpdate(@Param("orderId") Long orderId);

	@Query("select coalesce(sum(refund.amountPaise), 0) from PaymentRefund refund "
			+ "where refund.payment.id = :paymentId and refund.status = :status")
	long sumRefundedAmount(
			@Param("paymentId") Long paymentId,
			@Param("status") RefundStatus status);

	Optional<CustomerPayment> findFirstByCustomerOrder_Id(Long customerOrderId);
}
