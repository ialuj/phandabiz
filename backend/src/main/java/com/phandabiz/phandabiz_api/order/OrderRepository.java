package com.phandabiz.phandabiz_api.order;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, UUID> {
	List<Order> findByCustomerIdOrderByCreatedAtDesc(UUID customerId);

	List<Order> findByStoreIdOrderByCreatedAtDesc(UUID storeId);

	@Query("""
			SELECT o FROM Order o
			WHERE o.store.id = :storeId
			ORDER BY CASE WHEN o.status = :pendingStatus THEN 0 ELSE 1 END ASC,
			         o.createdAt DESC
			""")
	List<Order> findByStoreIdPendingFirst(@Param("storeId") UUID storeId,
			@Param("pendingStatus") OrderStatus pendingStatus);

	long countByStoreIdAndStatus(UUID storeId, OrderStatus status);

	@Query("""
			SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o
			WHERE o.store.id = :storeId AND o.status = :completedStatus
			""")
	BigDecimal sumTotalByStoreIdAndStatus(@Param("storeId") UUID storeId,
			@Param("completedStatus") OrderStatus completedStatus);

	@Query("""
			SELECT o FROM Order o
			WHERE o.store.id = :storeId
			ORDER BY CASE WHEN o.status = :pendingStatus THEN 0 ELSE 1 END ASC,
			         o.createdAt DESC
			""")
	List<Order> findByStoreIdPendingFirst(@Param("storeId") UUID storeId, @Param("pendingStatus") String pendingStatus);

	long countByStoreIdAndStatus(UUID storeId, String status);

	@Query("""
			SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o
			WHERE o.store.id = :storeId AND o.status = :completedStatus
			""")
	BigDecimal sumTotalByStoreIdAndStatus(@Param("storeId") UUID storeId,
			@Param("completedStatus") String completedStatus);

}
