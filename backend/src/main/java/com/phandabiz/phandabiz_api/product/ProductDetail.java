package com.phandabiz.phandabiz_api.product;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record ProductDetail(
    UUID id,
    UUID storeId,
    String storeName,
    String storeWhatsapp,
    UUID videoId,
    String videoUrl,
    List<String> imageUrls,
    String name,
    String description,
    BigDecimal price,
    String currency,
    Product.ProductType productType,
    Integer stock
) {}
