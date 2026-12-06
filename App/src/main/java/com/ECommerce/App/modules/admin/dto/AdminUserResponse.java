package com.ECommerce.App.modules.admin.dto;

import com.ECommerce.App.modules.user.User;
import com.ECommerce.App.modules.user.UserRole;

public record AdminUserResponse(Long id, String email, UserRole role) {

	public static AdminUserResponse from(User user) {
		return new AdminUserResponse(user.getId(), user.getEmail(), user.getRole());
	}
}
