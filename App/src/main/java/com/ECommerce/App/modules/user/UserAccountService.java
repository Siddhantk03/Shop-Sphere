package com.ECommerce.App.modules.user;

import com.ECommerce.App.modules.user.dto.UpdateProfileRequest;
import com.ECommerce.App.modules.user.dto.UserProfileResponse;
import com.ECommerce.App.modules.user.dto.UserResponse;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UserAccountService {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;

	public UserAccountService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
	}

	public User register(String email, String phoneNumber, String password) {
		if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new PasswordTooLongException();
		}
		String normalizedEmail = normalizeEmail(email);
		if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
			throw new EmailAlreadyRegisteredException();
		}

		try {
			return userRepository.save(new User(
					normalizedEmail,
					phoneNumber.trim(),
					passwordEncoder.encode(password)));
		} catch (DataIntegrityViolationException exception) {
			throw new EmailAlreadyRegisteredException();
		}
	}

	@Transactional(readOnly = true)
	public User findByEmail(String email) {
		return userRepository.findFirstByEmailIgnoreCase(normalizeEmail(email))
				.orElseThrow(InvalidCredentialsException::new);
	}

	@Transactional(readOnly = true)
	public UserResponse findResponseByEmail(String email) {
		return toResponse(findByEmail(email));
	}

	@Transactional(readOnly = true)
	public UserProfileResponse getProfile(String email) {
		User user = findByEmail(email);
		return new UserProfileResponse(
				user.getId(),
				user.getEmail(),
				user.getFullName(),
				user.getPhoneNumber(),
				user.getBio(),
				user.getRole().name());
	}

	public UserProfileResponse updateProfile(String email, UpdateProfileRequest request) {
		User user = findByEmail(email);
		String fullName = request.fullName() == null ? user.getFullName() : request.fullName().trim();
		String phoneNumber = request.phoneNumber() == null ? user.getPhoneNumber() : request.phoneNumber().trim();
		String bio = request.bio() == null ? user.getBio() : request.bio().trim();
		user.updateProfile(fullName, phoneNumber, bio);
		User saved = userRepository.save(user);
		return new UserProfileResponse(
				saved.getId(),
				saved.getEmail(),
				saved.getFullName(),
				saved.getPhoneNumber(),
				saved.getBio(),
				saved.getRole().name());
	}

	public UserResponse toResponse(User user) {
		return new UserResponse(
				user.getId(),
				user.getEmail(),
				user.getPhoneNumber(),
				user.getRole().name(),
				user.getFullName(),
				null,
				null);
	}

	public UserResponse toResponse(User user, String accessToken, String refreshToken) {
		return new UserResponse(
				user.getId(),
				user.getEmail(),
				user.getPhoneNumber(),
				user.getRole().name(),
				user.getFullName(),
				accessToken,
				refreshToken);
	}

	public void changePassword(User user, String password) {
		if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new PasswordTooLongException();
		}
		user.changePassword(passwordEncoder.encode(password));
		userRepository.save(user);
	}

	public static String normalizeEmail(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}
}
