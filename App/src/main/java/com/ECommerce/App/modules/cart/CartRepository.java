package com.ECommerce.App.modules.cart;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CartRepository extends JpaRepository<Cart, Long> {

	Optional<Cart> findFirstByUser_Id(Long userId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select cart from Cart cart where cart.user.id = :userId")
	Optional<Cart> findForUpdateByUserId(@Param("userId") Long userId);
}
