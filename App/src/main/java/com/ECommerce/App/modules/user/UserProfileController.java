package com.ECommerce.App.modules.user;

import com.ECommerce.App.modules.user.dto.UpdateProfileRequest;
import com.ECommerce.App.modules.user.dto.UserProfileResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user")
public class UserProfileController {

	private final UserAccountService userAccountService;

	public UserProfileController(UserAccountService userAccountService) {
		this.userAccountService = userAccountService;
	}

	@GetMapping("/profile")
	public UserProfileResponse getProfile(Authentication authentication) {
		return userAccountService.getProfile(authentication.getName());
	}

	@PutMapping("/profile")
	public UserProfileResponse updateProfile(
			Authentication authentication,
			@Valid @RequestBody UpdateProfileRequest request) {
		return userAccountService.updateProfile(authentication.getName(), request);
	}
}
