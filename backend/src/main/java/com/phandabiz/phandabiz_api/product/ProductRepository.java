package com.phandabiz.phandabiz_api.product;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, UUID> {
    List<Product> findByStoreIdOrderByCreatedAtDesc(UUID storeId);
    Optional<Product> findFirstByVideoIdAndStatus(UUID videoId, Product.Status status);
}
