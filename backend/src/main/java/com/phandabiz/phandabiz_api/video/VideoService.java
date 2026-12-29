package com.phandabiz.phandabiz_api.video;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.phandabiz.phandabiz_api.common.ResourceNotFoundException;
import com.phandabiz.phandabiz_api.product.Product;
import com.phandabiz.phandabiz_api.product.ProductRepository;
import com.phandabiz.phandabiz_api.store.Store;
import com.phandabiz.phandabiz_api.store.StoreRepository;

import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MinioClient;
import io.minio.http.Method;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class VideoService {

	@Autowired
    private VideoRepository videoRepository;
	
	@Autowired
    private VideoTaskRepository videoTaskRepository;
	
	@Autowired
    private StoreRepository storeRepository;
	
	@Autowired
    private ProductRepository productRepository;
	
	@Autowired
    private MinioClient minioClient;

    @Value("${minio.raw-bucket:raw-videos}")
    private String rawBucket;

    @Transactional
    public VideoController.UploadUrlResponse createUploadUrl(UUID userId, VideoController.UploadUrlRequest req) {
        Store store = storeRepository.findByOwnerId(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Loja não encontrada para este comerciante."));

        UUID videoId = UUID.randomUUID();
        String objectKey = store.getId() + "/" + videoId + ".mp4";

        Video video = videoRepository.save(Video.builder()
            .id(videoId)
            .store(store)
            .title(req.title().trim())
            .caption(req.caption())
            .rawObjectKey(objectKey)
            .durationSeconds(req.durationSeconds())
            .status(Video.Status.UPLOADING)
            .build());

        try {
            String presignedUrl = minioClient.getPresignedObjectUrl(
                GetPresignedObjectUrlArgs.builder()
                    .method(Method.PUT)
                    .bucket(rawBucket)
                    .object(objectKey)
                    .expiry(15, TimeUnit.MINUTES)
                    .build()
            );
            return new VideoController.UploadUrlResponse(video.getId(), presignedUrl);
        } catch (Exception e) {
            throw new RuntimeException("Erro ao gerar URL de upload no armazenamento.", e);
        }
    }

    @Transactional
    public void confirmUpload(UUID userId, UUID videoId) {
        Video video = videoRepository.findById(videoId)
            .orElseThrow(() -> new ResourceNotFoundException("Vídeo não encontrado."));

        if (!video.getStore().getOwner().getId().equals(userId)) {
            throw new SecurityException("Sem permissão para confirmar este vídeo.");
        }

        video.setStatus(Video.Status.TRANSCODING);
        videoRepository.save(video);

        videoTaskRepository.save(VideoTask.builder()
            .video(video)
            .status(VideoTask.Status.PENDING)
            .build());
    }

    @Transactional(readOnly = true)
    public Page<VideoController.FeedItemDto> getRankedFeed(int page, int size) {
        return videoRepository.findRankedFeed(PageRequest.of(page, Math.min(size, 20)))
            .map(v -> {
                Product p = productRepository
                    .findFirstByVideoIdAndStatus(v.getId(), Product.Status.ACTIVE)
                    .orElse(null);

                return new VideoController.FeedItemDto(
                    v.getId(), v.getTitle(), v.getCaption(), v.getVideoUrl(), v.getThumbnailUrl(),
                    v.getViewCount(), v.getLikeCount(), v.getStore().getId(), v.getStore().getName(),
                    p != null ? p.getId() : null,
                    p != null ? p.getName() : null,
                    p != null ? p.getPrice() : null,
                    p != null ? p.getCurrency() : "MZN"
                );
            });
    }

    @Transactional(readOnly = true)
    public List<VideoController.MerchantVideoDto> getMerchantVideos(UUID userId) {
        Store store = storeRepository.findByOwnerId(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Loja não encontrada."));

        return videoRepository.findByStoreIdOrderByCreatedAtDesc(store.getId()).stream()
            .map(v -> new VideoController.MerchantVideoDto(
                v.getId(), v.getTitle(), v.getStatus(), v.getVideoUrl(),
                v.getThumbnailUrl(), v.getViewCount(), v.getLikeCount(), v.getCreatedAt()
            ))
            .toList();
    }
}

