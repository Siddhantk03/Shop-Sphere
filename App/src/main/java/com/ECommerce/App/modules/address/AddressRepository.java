package com.ECommerce.App.modules.address;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AddressRepository extends JpaRepository<Address, Long> {

	List<Address> findAllByUser_IdOrderByIsDefaultDescIdDesc(Long userId);

	Optional<Address> findByIdAndUser_Id(Long id, Long userId);

	boolean existsByUser_Id(Long userId);

	@Modifying
	@Query("update Address a set a.isDefault = false where a.user.id = :userId and a.isDefault = true")
	void clearDefaultForUser(@Param("userId") Long userId);
}
