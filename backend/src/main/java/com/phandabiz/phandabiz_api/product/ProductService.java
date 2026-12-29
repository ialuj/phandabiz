package com.phandabiz.phandabiz_api.product;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.phandabiz.phandabiz_api.common.ResourceNotFoundException;
import com.phandabiz.phandabiz_api.product.ProductController.ImageUploadUrlResponse;
import com.phandabiz.phandabiz_api.product.ProductController.UpdateStockRequest;
import com.phandabiz.phandabiz_api.store.Store;
import com.phandabiz.phandabiz_api.store.StoreRepository;
import com.phandabiz.phandabiz_api.video.Video;
import com.phandabiz.phandabiz_api.video.VideoRepository;

import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MinioClient;
import io.minio.RemoveObjectArgs;
import io.minio.http.Method;

@Service
public class ProductService {

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private StoreRepository storeRepository;

	@Autowired
	private VideoRepository videoRepository;

	@Autowired
	private ProductImageRepository productImageRepository;

	@Autowired
	private MinioClient minioClient;

	@Value("${minio.public-bucket:public-videos}")
	private String publicBucket;

	@Value("${minio.public-url:http://localhost:9000}")
	private String minioPublicUrl;

	@Transactional
	public ProductController.ProductDetailDto createProduct(UUID userId, ProductController.CreateProductRequest req) {
		Store store = storeRepository.findByOwnerId(userId)
				.orElseThrow(() -> new ResourceNotFoundException("Loja não encontrada."));

		Video video = null;
		if (req.videoId() != null) {
			video = videoRepository.findById(req.videoId())
					.orElseThrow(() -> new ResourceNotFoundException("Vídeo associado não encontrado."));
			if (!video.getStore().getId().equals(store.getId())) {
				throw new SecurityException("O vídeo não pertence à tua loja.");
			}
		}

		Integer stock = req.productType() == Product.ProductType.SERVICE ? null : req.stock();

		Product saved = productRepository.save(Product.builder().store(store).video(video).name(req.name().trim())
				.description(req.description()).price(req.price()).currency("MZN").productType(req.productType())
				.stock(stock).status(Product.Status.ACTIVE).build());

		return toDetailDto(saved);
	}

	@Transactional(readOnly = true)
	public ProductController.ProductDetailDto getProduct(UUID id) {
		Product p = productRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado."));
		return toDetailDto(p);
	}

	@Transactional(readOnly = true)
	public List<ProductController.ProductDetailDto> getMerchantProducts(UUID userId) {
		Store store = storeRepository.findByOwnerId(userId)
				.orElseThrow(() -> new ResourceNotFoundException("Loja não encontrada."));
		return productRepository.findByStoreIdOrderByCreatedAtDesc(store.getId()).stream().map(this::toDetailDto)
				.toList();
	}

	private ProductController.ProductDetailDto toDetailDto(Product p) {
		return new ProductController.ProductDetailDto(p.getId(), p.getName(), p.getDescription(), p.getPrice(),
				p.getCurrency(), p.getProductType(), p.getStock(), p.getStatus(), p.getStore().getId(),
				p.getStore().getName(), p.getStore().getWhatsapp(),
				p.getVideo() != null ? p.getVideo().getVideoUrl() : null);
	}

	@Transactional
	public ImageUploadUrlResponse createImageUploadUrl(UUID productId, String contentType, String principalName)
			throws Exception {
		Product product = getOwnedProduct(productId, principalName);

		long currentCount = productImageRepository.countByProductId(productId);
		if (currentCount >= 5) {
			throw new IllegalStateException("Limite máximo de 5 fotos por produto atingido.");
		}

		String ext = contentType != null && contentType.contains("webp") ? "webp" : "jpg";
		String objectKey = "products/" + product.getStore().getId() + "/" + productId + "/" + UUID.randomUUID() + "."
				+ ext;

		String uploadUrl = minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder().method(Method.PUT)
				.bucket(publicBucket).object(objectKey).expiry(10, TimeUnit.MINUTES).build());

		String publicUrl = buildPublicUrl(objectKey);

		ProductImage img = ProductImage.builder().product(product).imageUrl(publicUrl).sortOrder((int) currentCount)
				.build();
		productImageRepository.save(img);

		return new ImageUploadUrlResponse(img.getId().toString(), uploadUrl, publicUrl);
	}

	private Product getOwnedProduct(UUID productId, String principalName) {
		Product product = productRepository.findById(productId)
				.orElseThrow(() -> new IllegalArgumentException("Produto não encontrado."));

		var owner = product.getStore().getOwner();
		boolean isOwner = principalName.equals(owner.getPhone()) || principalName.equals(owner.getId().toString());

		if (!isOwner) {
			throw new SecurityException("Não tens permissão para alterar este produto.");
		}

		return product;
	}

	private String buildPublicUrl(String objectKey) {
		String baseUrl = minioPublicUrl.endsWith("/") ? minioPublicUrl.substring(0, minioPublicUrl.length() - 1)
				: minioPublicUrl;

		if (baseUrl.contains(".r2.dev")) {
			return baseUrl + "/" + objectKey;
		}
		return baseUrl + "/" + publicBucket + "/" + objectKey;
	}

	@Transactional
	public ProductDetail updateProduct(UUID productId, UpdateProductRequest req, String principalName) {
		Product product = getOwnedProduct(productId, principalName);

		product.setName(req.name().trim());
		product.setDescription(req.description());
		product.setPrice(req.price());
		product.setProductType(req.productType());

		if (req.productType() == Product.ProductType.PHYSICAL) {
			int safeStock = req.stock() != null ? Math.max(0, req.stock()) : 0;
			product.setStock(safeStock);
		} else {
			product.setStock(null);
		}

		if (req.videoId() != null) {
			Video video = videoRepository.findById(req.videoId())
					.orElseThrow(() -> new IllegalArgumentException("Vídeo não encontrado."));
			product.setVideo(video);
		} else {
			product.setVideo(null);
		}

		productRepository.save(product);
		return toDetail(product);
	}

	@Transactional
	public ProductDetail updateStock(UUID productId, UpdateStockRequest req, String principalName) {
		Product product = getOwnedProduct(productId, principalName);

		if (product.getProductType() != Product.ProductType.PHYSICAL) {
			throw new IllegalStateException("Apenas produtos físicos têm controlo de stock.");
		}

		int current = product.getStock() != null ? product.getStock() : 0;
		int updated;

		if (req.delta() != null) {
			updated = Math.max(0, current + req.delta());
		} else if (req.stock() != null) {
			updated = Math.max(0, req.stock());
		} else {
			throw new IllegalArgumentException("Informa 'stock' ou 'delta'.");
		}

		product.setStock(updated);
		productRepository.save(product);
		return toDetail(product);
	}

	@Transactional
	public void deleteProduct(UUID productId, String principalName) {
		Product product = getOwnedProduct(productId, principalName);

		// Remover fotos do R2 (best-effort)
		var images = productImageRepository.findByProductIdOrderBySortOrderAsc(productId);
		for (ProductImage img : images) {
			removePublicUrlQuietly(img.getImageUrl());
		}

		productRepository.delete(product);
	}

	private void removePublicUrlQuietly(String imageUrl) {
		if (imageUrl == null || !imageUrl.contains("/products/"))
			return;
		try {
			String objectKey = imageUrl.substring(imageUrl.indexOf("products/"));
			minioClient.removeObject(RemoveObjectArgs.builder().bucket(publicBucket).object(objectKey).build());
		} catch (Exception ignored) {
		}
	}

	private ProductDetail toDetail(Product product) {
		List<String> imageUrls = productImageRepository.findByProductIdOrderBySortOrderAsc(product.getId()).stream()
				.map(ProductImage::getImageUrl).toList();

		var store = product.getStore();
		var video = product.getVideo();

		return new ProductDetail(product.getId(), store.getId(), store.getName(), store.getWhatsapp(),
				video != null ? video.getId() : null, video != null ? video.getVideoUrl() : null, imageUrls,
				product.getName(), product.getDescription(), product.getPrice(),
				product.getCurrency() != null ? product.getCurrency() : "MZN", product.getProductType(),
				product.getStock());
	}

}
