package com.ECommerce.App.modules.admin.dto;

import java.time.LocalDate;
import java.util.List;

public record AdminDashboardResponse(
		LocalDate from,
		LocalDate to,
		String revenueDefinition,
		long revenuePaise,
		long orderCount,
		long paidOrderCount,
		long customerCount,
		long productCount,
		List<LowStockItem> lowStockItems,
		List<RecentActivity> recentActivity) {

	public record LowStockItem(Long productId, String name, int availableStock, int threshold) {
	}

	public record RecentActivity(String action, String entityType, String summary, String actorEmail, String createdAt) {
	}
}
