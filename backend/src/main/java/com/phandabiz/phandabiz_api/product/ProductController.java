package com.phandabiz.phandabiz_api.product;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

	@Autowired
    private ProductService productService;

    public record CreateProductRequest(
        UUID videoId,
        @NotBlank String name,
        String description,
        @NotNull @DecimalMin("0.0") BigDecimal price,
        @NotNull Product.ProductType productType,
        Integer stock
    ) {}

    public record ProductDetailDto(
        UUID id, String name, String description, BigDecimal price, String currency,
        Product.ProductType productType, Integer stock, Product.Status status,
        UUID storeId, String storeName, String storeWhatsapp, String videoUrl
    ) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductDetailDto createProduct(
        @AuthenticationPrincipal UUID userId,
        @Valid @RequestBody CreateProductRequest req
    ) {
        return productService.createProduct(userId, req);
    }

    @GetMapping("/{id}")
    public ProductDetailDto getProduct(@PathVariable UUID id) {
        return productService.getProduct(id);
    }

    @GetMapping("/my")
    public List<ProductDetailDto> getMyProducts(@AuthenticationPrincipal UUID userId) {
        return productService.getMerchantProducts(userId);
    }
}

