package com.phandabiz.phandabiz_api.video;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface VideoTaskRepository extends JpaRepository<VideoTask, UUID> {
    Optional<VideoTask> findFirstByStatusOrderByCreatedAtAsc(VideoTask.Status status);
    
    void deleteByVideoId(UUID videoId);
}

