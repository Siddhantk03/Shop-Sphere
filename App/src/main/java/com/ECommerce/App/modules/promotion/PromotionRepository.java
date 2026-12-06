package com.ECommerce.App.modules.promotion;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PromotionRepository extends JpaRepository<Promotion, Long> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select promotion from Promotion promotion where upper(promotion.code) = upper(:code)")
	Optional<Promotion> findByCodeForUpdate(@Param("code") String code);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select promotion from Promotion promotion where promotion.id = :id")
	Optional<Promotion> findByIdForUpdate(@Param("id") Long id);

	Page<Promotion> findAllByOrderByIdDesc(Pageable pageable);

	boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);
}
