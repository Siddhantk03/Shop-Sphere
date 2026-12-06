package com.ECommerce.App.modules.user;

import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserRepository extends JpaRepository<User, Long> {

	Optional<User> findFirstByEmailIgnoreCase(String email);

	boolean existsByEmailIgnoreCase(String email);

	Page<User> findByRoleAndEmailContainingIgnoreCase(UserRole role, String email, Pageable pageable);

	long countByRole(UserRole role);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select user from User user where user.id = :id")
	Optional<User> findByIdForUpdate(@Param("id") Long id);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select user from User user where user.role = :role order by user.id")
	List<User> findAllByRoleForUpdate(@Param("role") UserRole role);
}
