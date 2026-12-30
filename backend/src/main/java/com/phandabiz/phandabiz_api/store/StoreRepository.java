package com.phandabiz.phandabiz_api.store;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface StoreRepository extends JpaRepository<Store, UUID> {
    Optional<Store> findByOwnerId(UUID ownerId);
    boolean existsByOwnerId(UUID ownerId);
    
    Optional<Store> findByOwnerPhone(String phone);
}

