package com.phandabiz.phandabiz_api.order;

import jakarta.validation.constraints.NotNull;

public record UpdateOrderStatusRequest(
    @NotNull Order.OrderStatus status
) {}
