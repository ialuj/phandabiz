package com.phandabiz.phandabiz_api.product;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, UUID> {
    List<Product> findByStoreIdOrderByCreatedAtDesc(UUID storeId);
    Optional<Product> findFirstByVideoIdAndStatus(UUID videoId, Product.Status status);
    
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Product p SET p.video = null WHERE p.video.id = :videoId")
    void clearVideoReference(@Param("videoId") UUID videoId);

}
