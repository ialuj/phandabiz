package com.phandabiz.phandabiz_api.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

	@Autowired
    private OrderService orderService;

    public record CreateOrderRequest(
        @NotNull UUID productId,
        @NotNull @Min(1) Integer quantity
    ) {}

    public record OrderResponse(
        UUID orderId, UUID productId, String productName,
        Integer quantity, BigDecimal unitPrice, BigDecimal total,
        String currency, Order.Status status, Instant createdAt
    ) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse createOrder(
        @AuthenticationPrincipal UUID userId,
        @Valid @RequestBody CreateOrderRequest req
    ) {
        return orderService.createOrder(userId, req);
    }

    @GetMapping("/my")
    public List<OrderResponse> getMyOrders(@AuthenticationPrincipal UUID userId) {
        return orderService.getCustomerOrders(userId);
    }

    @GetMapping("/store")
    public List<OrderResponse> getStoreOrders(@AuthenticationPrincipal UUID userId) {
        return orderService.getStoreOrders(userId);
    }
}

