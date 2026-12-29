package com.phandabiz.phandabiz_api.video;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Comparator;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import io.minio.DownloadObjectArgs;
import io.minio.MinioClient;
import io.minio.UploadObjectArgs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class VideoTranscoderWorker {

    private final VideoTaskRepository taskRepository;
    private final VideoRepository videoRepository;
    private final MinioClient minioClient;

    @Value("${minio.public-url:http://localhost:9000}")
    private String minioPublicUrl;

    @Value("${minio.raw-bucket:raw-videos}")
    private String rawBucket;

    @Value("${minio.public-bucket:public-videos}")
    private String publicBucket;

    @Scheduled(fixedDelay = 10000)
    @Transactional
    public void processNextTask() {
        var optTask = taskRepository.findFirstByStatusOrderByCreatedAtAsc(VideoTask.Status.PENDING);
        if (optTask.isEmpty()) {
            return;
        }

        VideoTask task = optTask.get();
        Video video = task.getVideo();
        task.setStatus(VideoTask.Status.PROCESSING);
        task.setUpdatedAt(Instant.now());
        taskRepository.save(task);

        Path tempDir = null;
        try {
            tempDir = Files.createTempDirectory("pb-video-");
            Path inputFile = tempDir.resolve("raw.mp4");
            Path output720p = tempDir.resolve("720p.mp4");
            Path thumbFile = tempDir.resolve("thumb.jpg");

            log.info("A descarregar vídeo {} do bucket {}", video.getId(), rawBucket);
            minioClient.downloadObject(DownloadObjectArgs.builder()
                .bucket(rawBucket)
                .object(video.getRawObjectKey())
                .filename(inputFile.toString())
                .build());

            log.info("A transcodificar vídeo {} para 720p...", video.getId());
            runFfmpeg(
                "ffmpeg", "-y", "-nostdin",
                "-i", inputFile.toString(),
                "-vf", "scale=-2:720",
                "-c:v", "libx264", "-preset", "fast", "-crf", "26",
                "-c:a", "aac", "-b:a", "128k",
                "-movflags", "+faststart",
                output720p.toString()
            );

            log.info("A gerar thumbnail para o vídeo {}...", video.getId());
            runFfmpeg(
                "ffmpeg", "-y", "-nostdin",
                "-i", output720p.toString(),
                "-ss", "00:00:01",
                "-vframes", "1",
                thumbFile.toString()
            );

            String publicVideoKey = video.getStore().getId() + "/" + video.getId() + "_720p.mp4";
            String publicThumbKey = video.getStore().getId() + "/" + video.getId() + "_thumb.jpg";

            minioClient.uploadObject(UploadObjectArgs.builder()
                .bucket(publicBucket)
                .object(publicVideoKey)
                .filename(output720p.toString())
                .contentType("video/mp4")
                .build());

            minioClient.uploadObject(UploadObjectArgs.builder()
                .bucket(publicBucket)
                .object(publicThumbKey)
                .filename(thumbFile.toString())
                .contentType("image/jpeg")
                .build());

            video.setVideoUrl(buildPublicUrl(publicVideoKey));
            video.setThumbnailUrl(buildPublicUrl(publicThumbKey));
            video.setStatus(Video.Status.READY);
            videoRepository.save(video);

            task.setStatus(VideoTask.Status.DONE);
            task.setErrorMessage(null);
            task.setUpdatedAt(Instant.now());
            taskRepository.save(task);

            log.info("Vídeo {} transcodificado com sucesso: {}", video.getId(), video.getVideoUrl());
        } catch (Exception e) {
            log.error("Falha na transcodificação do vídeo {}: {}", video.getId(), e.getMessage(), e);
            video.setStatus(Video.Status.FAILED);
            videoRepository.save(video);

            task.setStatus(VideoTask.Status.FAILED);
            task.setErrorMessage(e.getMessage());
            task.setUpdatedAt(Instant.now());
            taskRepository.save(task);
        } finally {
            if (tempDir != null) {
                try (var walk = Files.walk(tempDir)) {
                    walk.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
                } catch (Exception ignored) {
                }
            }
        }
    }

    private void runFfmpeg(String... command) throws Exception {
        ProcessBuilder pb = new ProcessBuilder(command);
        pb.inheritIO();
        Process process = pb.start();

        boolean finished = process.waitFor(2, TimeUnit.MINUTES);
        if (!finished) {
            process.destroyForcibly();
            throw new RuntimeException("FFmpeg excedeu o tempo limite de 2 minutos.");
        }

        int exitCode = process.exitValue();
        if (exitCode != 0) {
            throw new RuntimeException("FFmpeg terminou com código " + exitCode);
        }
    }

    private String buildPublicUrl(String objectKey) {
        String baseUrl = minioPublicUrl.endsWith("/")
            ? minioPublicUrl.substring(0, minioPublicUrl.length() - 1)
            : minioPublicUrl;

        // No Cloudflare R2 (.r2.dev), o domínio público já aponta diretamente para a raiz do bucket
        if (baseUrl.contains(".r2.dev")) {
            return baseUrl + "/" + objectKey;
        }
        return baseUrl + "/" + publicBucket + "/" + objectKey;
    }
}
