package com.phandabiz.phandabiz_api.product;

import java.math.BigDecimal;
import java.util.UUID;

public record UpdateProductRequest(
    UUID videoId,
    String name,
    String description,
    BigDecimal price,
    Product.ProductType productType,
    Integer stock
) {}
