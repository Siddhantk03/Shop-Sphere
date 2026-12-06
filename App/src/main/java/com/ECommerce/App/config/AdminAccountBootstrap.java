package com.ECommerce.App.config;

import com.ECommerce.App.modules.user.User;
import com.ECommerce.App.modules.user.UserRepository;
import com.ECommerce.App.modules.user.UserRole;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdminAccountBootstrap implements ApplicationRunner {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final String email;
	private final String password;

	public AdminAccountBootstrap(
			UserRepository userRepository,
			PasswordEncoder passwordEncoder,
			@Value("${admin.bootstrap.email:}") String email,
			@Value("${admin.bootstrap.password:}") String password) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.email = email.trim().toLowerCase(Locale.ROOT);
		this.password = password;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		if (email.isBlank() && password.isBlank()) return;
		if (email.isBlank() || password.isBlank()) {
			throw new IllegalStateException(
					"Set both ADMIN_BOOTSTRAP_EMAIL and ADMIN_BOOTSTRAP_PASSWORD to bootstrap the first admin.");
		}
		if (password.getBytes(StandardCharsets.UTF_8).length < 8
				|| password.getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new IllegalStateException(
					"ADMIN_BOOTSTRAP_PASSWORD must contain 8 to 72 UTF-8 bytes.");
		}
		if (userRepository.countByRole(UserRole.ADMIN) > 0) return;

		User admin = userRepository.findFirstByEmailIgnoreCase(email).orElse(null);
		if (admin != null && !passwordEncoder.matches(password, admin.getPasswordHash())) {
			throw new IllegalStateException(
					"ADMIN_BOOTSTRAP_PASSWORD must match the existing account password before promotion.");
		}
		if (admin == null) {
			admin = new User(email, null, passwordEncoder.encode(password));
		}
		admin.setRole(UserRole.ADMIN);
		userRepository.saveAndFlush(admin);
	}
}
