package com.phandabiz.phandabiz_api.video;

import java.time.Instant;
import java.util.UUID;

import com.phandabiz.phandabiz_api.store.Store;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "videos")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Video {

	public enum Status {
		UPLOADING, TRANSCODING, READY, FAILED
	}

	@Id
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "store_id", nullable = false)
	private Store store;

	@Column(nullable = false, length = 150)
	private String title;

	private String caption;

	@Column(name = "raw_object_key")
	private String rawObjectKey;

	@Column(name = "video_url")
	private String videoUrl;

	@Column(name = "thumbnail_url")
	private String thumbnailUrl;

	@Column(name = "duration_seconds", nullable = false)
	private Integer durationSeconds;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private Status status;

	@Column(name = "view_count", nullable = false)
	private long viewCount;

	@Column(name = "like_count", nullable = false)
	private long likeCount;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@PrePersist
	void prePersist() {
		if (id == null)
			id = UUID.randomUUID();
		if (createdAt == null)
			createdAt = Instant.now();
		if (status == null)
			status = Status.UPLOADING;
	}
}
