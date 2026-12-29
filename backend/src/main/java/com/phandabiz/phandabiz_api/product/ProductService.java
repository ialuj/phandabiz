package com.phandabiz.phandabiz_api.product;

import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.phandabiz.phandabiz_api.common.ResourceNotFoundException;
import com.phandabiz.phandabiz_api.store.Store;
import com.phandabiz.phandabiz_api.store.StoreRepository;
import com.phandabiz.phandabiz_api.video.Video;
import com.phandabiz.phandabiz_api.video.VideoRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProductService {

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private StoreRepository storeRepository;

	@Autowired
	private VideoRepository videoRepository;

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
}
