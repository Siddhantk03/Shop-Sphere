package com.ECommerce.App.config;

import com.ECommerce.App.modules.user.UserRepository;
import com.ECommerce.App.modules.user.UserRole;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationResult;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;

@Component
public class AdminAuthorizationManager implements AuthorizationManager<RequestAuthorizationContext> {

	private final UserRepository userRepository;

	public AdminAuthorizationManager(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@Override
	public AuthorizationResult authorize(
			java.util.function.Supplier<? extends Authentication> authentication,
			RequestAuthorizationContext context) {
		Authentication current = authentication.get();
		boolean allowed = current != null
				&& current.isAuthenticated()
				&& userRepository.findFirstByEmailIgnoreCase(current.getName())
						.map(user -> user.getRole() == UserRole.ADMIN)
						.orElse(false);
		return new AuthorizationDecision(allowed);
	}
}
