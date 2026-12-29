package com.phandabiz.phandabiz_api.video;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface VideoRepository extends JpaRepository<Video, UUID> {

    List<Video> findByStoreIdOrderByCreatedAtDesc(UUID storeId);

    @Query(value = """
        SELECT v.* FROM videos v
        LEFT JOIN (
            SELECT video_id, AVG(watched_seconds) AS avg_watched
            FROM video_views
            WHERE created_at >= NOW() - INTERVAL '7 days'
            GROUP BY video_id
        ) vw ON vw.video_id = v.id
        WHERE v.status = 'READY'
        ORDER BY (
            (COALESCE(vw.avg_watched / NULLIF(v.duration_seconds, 0), 0.5) * 0.4) +
            (COALESCE(v.like_count::float / NULLIF(v.view_count, 0), 0.0) * 0.3) +
            (CASE WHEN v.created_at >= NOW() - INTERVAL '48 hours' THEN 1.0 ELSE 0.0 END * 0.2) +
            (RANDOM() * 0.1)
        ) DESC
        """,
        countQuery = "SELECT COUNT(*) FROM videos WHERE status = 'READY'",
        nativeQuery = true)
    Page<Video> findRankedFeed(Pageable pageable);
    
}

