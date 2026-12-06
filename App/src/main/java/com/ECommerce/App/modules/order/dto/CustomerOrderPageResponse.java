package com.ECommerce.App.modules.order.dto;

import java.util.List;
import org.springframework.data.domain.Page;

public record CustomerOrderPageResponse(
		List<CustomerOrderSummaryResponse> items,
		int page,
		int size,
		long totalElements,
		int totalPages) {

	public static CustomerOrderPageResponse from(Page<CustomerOrderSummaryResponse> page) {
		return new CustomerOrderPageResponse(
				page.getContent(),
				page.getNumber(),
				page.getSize(),
				page.getTotalElements(),
				page.getTotalPages());
	}
}
