package com.phandabiz.phandabiz_api.product;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "product_images")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductImage {
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "product_id", nullable = false)
	private Product product;

	@Column(nullable = false)
	private String imageUrl;

	@Column(nullable = false)
	private int sortOrder;

	@Builder.Default
	@Column(name = "created_at", nullable = false)
	private Instant createdAt = Instant.now();

}
