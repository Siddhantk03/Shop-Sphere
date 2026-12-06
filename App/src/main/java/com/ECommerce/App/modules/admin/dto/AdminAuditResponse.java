package com.ECommerce.App.modules.admin.dto;

import com.ECommerce.App.modules.admin.AdminAuditLog;
import java.time.Instant;

public record AdminAuditResponse(
		Long id,
		Long actorUserId,
		String actorEmail,
		String action,
		String entityType,
		String entityId,
		String summary,
		Instant createdAt) {

	public static AdminAuditResponse from(AdminAuditLog entry) {
		return new AdminAuditResponse(
				entry.getId(),
				entry.getActorUserId(),
				entry.getActorEmail(),
				entry.getAction(),
				entry.getEntityType(),
				entry.getEntityId(),
				entry.getSummary(),
				entry.getCreatedAt());
	}
}
