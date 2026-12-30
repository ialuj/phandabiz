package com.phandabiz.phandabiz_api.order;

import java.math.BigDecimal;
import java.util.UUID;

public record NewOrderEvent(
    UUID merchantUserId,
    UUID orderId,
    String productName,
    Integer quantity,
    BigDecimal total,
    String currency
) {}
