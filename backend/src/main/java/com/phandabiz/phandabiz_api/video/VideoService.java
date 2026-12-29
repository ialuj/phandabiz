package com.phandabiz.phandabiz_api.video;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import io.minio.RemoveObjectArgs;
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

	@Value("${minio.public-bucket:public-videos}")
	private String publicBucket;

	Logger log = LoggerFactory.getLogger(VideoService.class);

	@Transactional
	public VideoController.UploadUrlResponse createUploadUrl(UUID userId, VideoController.UploadUrlRequest req) {
		Store store = storeRepository.findByOwnerId(userId)
				.orElseThrow(() -> new ResourceNotFoundException("Loja não encontrada para este comerciante."));

		UUID videoId = UUID.randomUUID();
		String objectKey = store.getId() + "/" + videoId + ".mp4";

		Video video = videoRepository.save(Video.builder().id(videoId).store(store).title(req.title().trim())
				.caption(req.caption()).rawObjectKey(objectKey).durationSeconds(req.durationSeconds())
				.status(Video.Status.UPLOADING).build());

		try {
			String presignedUrl = minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
					.method(Method.PUT).bucket(rawBucket).object(objectKey).expiry(15, TimeUnit.MINUTES).build());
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

		videoTaskRepository.save(VideoTask.builder().video(video).status(VideoTask.Status.PENDING).build());
	}

	@Transactional(readOnly = true)
	public Page<VideoController.FeedItemDto> getRankedFeed(int page, int size) {
		return videoRepository.findRankedFeed(PageRequest.of(page, Math.min(size, 20))).map(v -> {
			Product p = productRepository.findFirstByVideoIdAndStatus(v.getId(), Product.Status.ACTIVE).orElse(null);

			return new VideoController.FeedItemDto(v.getId(), v.getTitle(), v.getCaption(), v.getVideoUrl(),
					v.getThumbnailUrl(), v.getViewCount(), v.getLikeCount(), v.getStore().getId(),
					v.getStore().getName(), p != null ? p.getId() : null, p != null ? p.getName() : null,
					p != null ? p.getPrice() : null, p != null ? p.getCurrency() : "MZN");
		});
	}

	@Transactional(readOnly = true)
	public List<VideoController.MerchantVideoDto> getMerchantVideos(UUID userId) {
		Store store = storeRepository.findByOwnerId(userId)
				.orElseThrow(() -> new ResourceNotFoundException("Loja não encontrada."));

		return videoRepository.findByStoreIdOrderByCreatedAtDesc(store.getId()).stream()
				.map(v -> new VideoController.MerchantVideoDto(v.getId(), v.getTitle(), v.getStatus(), v.getVideoUrl(),
						v.getThumbnailUrl(), v.getViewCount(), v.getLikeCount(), v.getCreatedAt()))
				.toList();
	}

	@Transactional
	public Video updateVideo(UUID videoId, UpdateVideoRequest req, String principalName) {
		Video video = getOwnedVideo(videoId, principalName);
		video.setTitle(req.title().trim());
		video.setCaption(req.caption() != null ? req.caption().trim() : null);
		return videoRepository.save(video);
	}

	@Transactional
	public void deleteVideo(UUID videoId, String principalName) {
		Video video = getOwnedVideo(videoId, principalName);
		UUID storeId = video.getStore().getId();
		String rawObjectKey = video.getRawObjectKey();

		// 1. Apagar tarefas ligadas ao vídeo e confirmar já na BD
		videoTaskRepository.deleteByVideoId(videoId);
		videoTaskRepository.flush();

		// 2. Desassociar produtos ligados a este vídeo
		productRepository.clearVideoReference(videoId);

		// 3. Remover ficheiros do R2 (best-effort)
		removeObjectQuietly(rawBucket, rawObjectKey);
		removeObjectQuietly(publicBucket, storeId + "/" + videoId + "_720p.mp4");
		removeObjectQuietly(publicBucket, storeId + "/" + videoId + "_thumb.jpg");

		// 4. Apagar o vídeo usando deleteById (contexto JPA já foi limpo acima)
		videoRepository.deleteById(videoId);
	}

	private Video getOwnedVideo(UUID videoId, String principalName) {
		Video video = videoRepository.findById(videoId)
				.orElseThrow(() -> new IllegalArgumentException("Vídeo não encontrado."));

		var owner = video.getStore().getOwner();
		boolean isOwner = principalName.equals(owner.getPhone()) || principalName.equals(owner.getId().toString());

		if (!isOwner) {
			throw new SecurityException("Não tens permissão para alterar este vídeo.");
		}
		return video;
	}

	private void removeObjectQuietly(String bucket, String objectKey) {
		if (objectKey == null || objectKey.isBlank())
			return;
		try {
			minioClient.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(objectKey).build());
		} catch (Exception e) {
			log.warn("Não foi possível remover objeto {}/{} do R2: {}", bucket, objectKey, e.getMessage());
		}
	}

}
