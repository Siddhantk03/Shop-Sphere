package com.ECommerce.App.modules.product;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {

	List<Product> findAllByCategory_Id(Long categoryId);

	List<Product> findAllByArchivedFalse();

	List<Product> findAllByCategory_IdAndArchivedFalse(Long categoryId);

	Page<Product> findAllByNameContainingIgnoreCaseAndArchivedFalse(String name, Pageable pageable);

	Page<Product> findAllByNameContainingIgnoreCase(String name, Pageable pageable);

	List<Product> findTop5ByArchivedFalseAndStockQuantityLessThanEqualOrderByStockQuantityAsc(int threshold);

	long countByArchivedFalse();

	@Query("select product from Product product where product.archived = false "
			+ "and product.stockQuantity - product.reservedQuantity <= :threshold "
			+ "order by product.stockQuantity - product.reservedQuantity asc")
	List<Product> findLowStock(@Param("threshold") int threshold, org.springframework.data.domain.Pageable pageable);

	boolean existsByCategory_Id(Long categoryId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select product from Product product where product.id = :id")
	Optional<Product> findByIdForUpdate(@Param("id") Long id);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select product from Product product where product.id in :ids order by product.id")
	List<Product> findAllByIdInForUpdate(@Param("ids") Collection<Long> ids);
}
