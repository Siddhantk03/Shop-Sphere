package com.ECommerce.App.modules.order;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerOrderRepository extends JpaRepository<CustomerOrder, Long> {

	boolean existsByItems_Product_Id(Long productId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select customerOrder from CustomerOrder customerOrder where customerOrder.id = :id")
	Optional<CustomerOrder> findByIdForUpdate(@Param("id") Long id);

	Page<CustomerOrder> findAllByOrderByCreatedAtDesc(Pageable pageable);

	Page<CustomerOrder> findAllByUser_IdOrderByCreatedAtDesc(Long userId, Pageable pageable);

	@Query("select distinct customerOrder from CustomerOrder customerOrder "
			+ "left join fetch customerOrder.items "
			+ "where customerOrder.id = :orderId and customerOrder.user.id = :userId")
	Optional<CustomerOrder> findOrderWithItemsForUser(
			@Param("orderId") Long orderId,
			@Param("userId") Long userId);

	Page<CustomerOrder> findByRazorpayOrderIdContainingIgnoreCaseOrUser_EmailContainingIgnoreCaseOrderByCreatedAtDesc(
			String orderId, String email, Pageable pageable);

	long countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant from, Instant to);

	long countByStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
			OrderStatus status, Instant from, Instant to);

	long countByUser_Id(Long userId);

	@Query("select coalesce(sum(customerOrder.amountPaise), 0) from CustomerOrder customerOrder "
			+ "where customerOrder.status = :status and customerOrder.createdAt >= :from "
			+ "and customerOrder.createdAt < :to")
	long sumPaidAmountBetween(
			@Param("status") OrderStatus status,
			@Param("from") Instant from,
			@Param("to") Instant to);

	Optional<CustomerOrder> findFirstByRazorpayOrderIdAndUser_Id(String razorpayOrderId, Long userId);

	Optional<CustomerOrder> findFirstByUser_IdAndStatusOrderByCreatedAtDesc(Long userId, OrderStatus status);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select customerOrder from CustomerOrder customerOrder "
			+ "where customerOrder.razorpayOrderId = :razorpayOrderId "
			+ "and customerOrder.user.id = :userId")
	Optional<CustomerOrder> findForUpdateByRazorpayOrderIdAndUserId(
			@Param("razorpayOrderId") String razorpayOrderId,
			@Param("userId") Long userId);
}
