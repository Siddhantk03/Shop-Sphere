package com.ECommerce.App.modules.admin.dto;

import com.ECommerce.App.modules.order.FulfillmentStatus;
import jakarta.validation.constraints.NotNull;

public record FulfillmentRequest(@NotNull FulfillmentStatus status) {
}
