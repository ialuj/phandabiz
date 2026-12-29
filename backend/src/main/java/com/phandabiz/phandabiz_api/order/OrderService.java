package com.phandabiz.phandabiz_api.order;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.phandabiz.phandabiz_api.common.ResourceNotFoundException;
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
}
