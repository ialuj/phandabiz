package com.phandabiz.phandabiz_api.order;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.phandabiz.phandabiz_api.common.ResourceNotFoundException;
import com.phandabiz.phandabiz_api.order.OrderController.OrderResponse;
import com.phandabiz.phandabiz_api.product.Product;
import com.phandabiz.phandabiz_api.product.ProductRepository;
import com.phandabiz.phandabiz_api.store.Store;
import com.phandabiz.phandabiz_api.store.StoreRepository;
import com.phandabiz.phandabiz_api.user.User;
import com.phandabiz.phandabiz_api.user.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrderService {

	@Autowired
    private OrderRepository orderRepository;
	
	@Autowired
    private ProductRepository productRepository;
	
	@Autowired
    private UserRepository userRepository;
	
	@Autowired
    private StoreRepository storeRepository;

    @Transactional
    public OrderController.OrderResponse createOrder(UUID userId, OrderController.CreateOrderRequest req) {
        User customer = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Utilizador não encontrado."));

        Product product = productRepository.findById(req.productId())
            .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado."));

        if (product.getStatus() != Product.Status.ACTIVE) {
            throw new IllegalArgumentException("Este produto não está disponível.");
        }

        if (product.getProductType() == Product.ProductType.PHYSICAL && product.getStock() != null) {
            if (product.getStock() < req.quantity()) {
                throw new IllegalArgumentException("Stock insuficiente.");
            }
            product.setStock(product.getStock() - req.quantity());
            productRepository.save(product);
        }

        BigDecimal total = product.getPrice().multiply(BigDecimal.valueOf(req.quantity()));

        Order order = orderRepository.save(Order.builder()
            .customer(customer)
            .store(product.getStore())
            .product(product)
            .quantity(req.quantity())
            .unitPrice(product.getPrice())
            .total(total)
            .status(Order.Status.PENDING)
            .build());

        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public List<OrderController.OrderResponse> getCustomerOrders(UUID userId) {
        return orderRepository.findByCustomerIdOrderByCreatedAtDesc(userId)
            .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<OrderController.OrderResponse> getStoreOrders(UUID userId) {
        Store store = storeRepository.findByOwnerId(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Loja não encontrada."));
        return orderRepository.findByStoreIdOrderByCreatedAtDesc(store.getId())
            .stream().map(this::toResponse).toList();
    }

    private OrderController.OrderResponse toResponse(Order o) {
        return new OrderController.OrderResponse(
            o.getId(), o.getProduct().getId(), o.getProduct().getName(),
            o.getQuantity(), o.getUnitPrice(), o.getTotal(),
            o.getProduct().getCurrency(), o.getStatus(), o.getCreatedAt()
        );
    }
    
    @Transactional(readOnly = true)
    public List<OrderResponse> getStoreOrders(String principalName) {
        Store store = getOwnedStore(principalName);
        return orderRepository
            .findByStoreIdPendingFirst(store.getId(), Order.OrderStatus.PENDING)
            .stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public StoreOrdersSummary getStoreSummary(String principalName) {
        Store store = getOwnedStore(principalName);

        long pendingCount = orderRepository.countByStoreIdAndStatus(
            store.getId(), Order.OrderStatus.PENDING
        );
        long completedCount = orderRepository.countByStoreIdAndStatus(
            store.getId(), Order.OrderStatus.COMPLETED
        );
        BigDecimal walletTotal = orderRepository.sumTotalByStoreIdAndStatus(
            store.getId(), Order.OrderStatus.COMPLETED
        );

        return new StoreOrdersSummary(pendingCount, completedCount, walletTotal, "MZN");
    }

    @Transactional
    public OrderResponse updateOrderStatus(UUID orderId, Order.OrderStatus newStatus, String principalName) {
        Store store = getOwnedStore(principalName);
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new IllegalArgumentException("Pedido não encontrado."));

        if (!order.getStore().getId().equals(store.getId())) {
            throw new SecurityException("Não tens permissão para alterar este pedido.");
        }

        order.setStatus(newStatus);
        orderRepository.save(order);
        return toResponse(order);
    }

    private Store getOwnedStore(String principalName) {
        // Se já tens um método semelhante no StoreRepository (ex: findByOwnerPhone / findByOwnerId), reutiliza-o
        return storeRepository.findByOwnerPhone(principalName)
            .or(() -> {
                try {
                    return storeRepository.findByOwnerId(UUID.fromString(principalName));
                } catch (IllegalArgumentException e) {
                    return Optional.empty();
                }
            })
            .orElseThrow(() -> new IllegalArgumentException("Loja não encontrada para este utilizador."));
    }
    
    private static final Set<String> ALLOWED_STATUSES = Set.of("PENDING", "COMPLETED", "CANCELLED");

    @Transactional(readOnly = true)
    public List<OrderResponse> getStoreOrders(String principalName) {
        Store store = getOwnedStore(principalName);
        return orderRepository
            .findByStoreIdPendingFirst(store.getId(), "PENDING")
            .stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public StoreOrdersSummary getStoreSummary(String principalName) {
        Store store = getOwnedStore(principalName);

        long pendingCount = orderRepository.countByStoreIdAndStatus(store.getId(), "PENDING");
        long completedCount = orderRepository.countByStoreIdAndStatus(store.getId(), "COMPLETED");
        BigDecimal walletTotal = orderRepository.sumTotalByStoreIdAndStatus(store.getId(), "COMPLETED");

        return new StoreOrdersSummary(pendingCount, completedCount, walletTotal, "MZN");
    }

    @Transactional
    public OrderResponse updateOrderStatus(UUID orderId, String newStatus, String principalName) {
        String normalized = newStatus.trim().toUpperCase();
        if (!ALLOWED_STATUSES.contains(normalized)) {
            throw new IllegalArgumentException("Estado de pedido inválido: " + newStatus);
        }

        Store store = getOwnedStore(principalName);
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new IllegalArgumentException("Pedido não encontrado."));

        if (!order.getStore().getId().equals(store.getId())) {
            throw new SecurityException("Não tens permissão para alterar este pedido.");
        }

        order.setStatus(normalized);
        orderRepository.save(order);
        return toResponse(order);
    }


}
