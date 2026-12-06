package com.ECommerce.App.modules.user;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RegistrationOtpRepository extends JpaRepository<RegistrationOtp, Long> {

	Optional<RegistrationOtp> findFirstByEmailIgnoreCase(String email);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select otp from RegistrationOtp otp where upper(otp.email) = upper(:email)")
	Optional<RegistrationOtp> findForUpdateByEmailIgnoreCase(@Param("email") String email);

	void deleteByEmailIgnoreCase(String email);
}
