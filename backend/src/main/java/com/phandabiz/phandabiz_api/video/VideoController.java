package com.phandabiz.phandabiz_api.video;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class VideoController {

	@Autowired
	private VideoService videoService;

	public record UploadUrlRequest(@NotBlank String title, String caption,
			@NotNull @Min(1) @Max(20) Integer durationSeconds) {
	}

	public record UploadUrlResponse(UUID videoId, String uploadUrl) {
	}

	public record FeedItemDto(UUID videoId, String title, String caption, String videoUrl, String thumbnailUrl,
			long viewCount, long likeCount, UUID storeId, String storeName, UUID productId, String productName,
			BigDecimal productPrice, String currency) {
	}

	public record MerchantVideoDto(UUID id, String title, Video.Status status, String videoUrl, String thumbnailUrl,
			long viewCount, long likeCount, Instant createdAt) {
	}

	@PostMapping("/api/videos/upload-url")
	@ResponseStatus(HttpStatus.CREATED)
	public UploadUrlResponse getUploadUrl(@AuthenticationPrincipal UUID userId,
			@Valid @RequestBody UploadUrlRequest req) {
		return videoService.createUploadUrl(userId, req);
	}

	@PostMapping("/api/videos/{id}/confirm")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void confirmUpload(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
		videoService.confirmUpload(userId, id);
	}

	@GetMapping("/api/videos/my")
	public List<MerchantVideoDto> getMyVideos(@AuthenticationPrincipal UUID userId) {
		return videoService.getMerchantVideos(userId);
	}

	@GetMapping("/api/feed")
	public Page<FeedItemDto> getFeed(@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size) {
		return videoService.getRankedFeed(page, size);
	}
}
