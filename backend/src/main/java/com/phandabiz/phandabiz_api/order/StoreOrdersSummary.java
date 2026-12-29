package com.phandabiz.phandabiz_api.order;

import java.math.BigDecimal;

public record StoreOrdersSummary(
    long pendingCount,
    long completedCount,
    BigDecimal walletTotal,
    String currency
) {}