package com.ECommerce.App.modules.admin.dto;

import com.ECommerce.App.modules.user.UserRole;
import jakarta.validation.constraints.NotNull;

public record AdminRoleRequest(@NotNull UserRole role) {
}
