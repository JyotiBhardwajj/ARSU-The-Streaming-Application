package com.example.arsu.service;

import com.example.arsu.config.FfmpegProperties;
import com.example.arsu.config.VideoProperties;
import com.example.arsu.exception.ResourceNotFoundException;
import com.example.arsu.model.Video;
import com.example.arsu.repository.VideoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CachePut;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class VideoService {

    private final VideoProperties videoProperties;
    private final FfmpegProperties ffmpegProperties;
    private final VideoRepository videoRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final RedisTemplate<String, Object> redisTemplate;

    private static final String TOPIC = "video-processing";

    /**
     * Upload video with MultipartFile support.
     */
    @Transactional
    public Video uploadVideo(Video video, MultipartFile multipartFile) throws IOException {
        validateVideoFile(multipartFile);

        // Save metadata to MongoDB
        video.setCreatedAt(new Date());
        video.setUpdatedAt(new Date());
        Video savedVideo = videoRepository.save(video);

        String storageDir = videoProperties.getStoragePath();
        String uniqueFileName = UUID.randomUUID().toString() + "_" + multipartFile.getOriginalFilename();
        Path videoDir = Paths.get(storageDir, savedVideo.getId());
        Path originalFilePath = videoDir.resolve(uniqueFileName);

        try {
            // Ensure directory exists and save original file
            Files.createDirectories(videoDir);
            Files.copy(multipartFile.getInputStream(), originalFilePath);

            // Convert video to HLS
            convertVideoToHLS(savedVideo.getId(), originalFilePath.toFile());

            // Set the URL to the local storage path
            video.setUrl(savedVideo.getId() + "/" + uniqueFileName);
            savedVideo = videoRepository.save(video);

            // Send Kafka notification
            kafkaTemplate.send(TOPIC, "Video processed successfully: " + video.getTitle());

            // Update cache
            updateRedisCache(savedVideo);

            return savedVideo;

        } catch (Exception e) {
            log.error("Error processing video upload for ID {}: {}", savedVideo.getId(), e.getMessage(), e);
            // Cleanup on failure
            deleteDirectory(videoDir);
            videoRepository.deleteById(savedVideo.getId());
            throw new IOException("Failed to process video: " + e.getMessage(), e);
        }
    }

    /**
     * Upload video with File support.
     */
    @Transactional
    public Video uploadVideo(Video video, File file) throws IOException {
        // Step 1: Save metadata to MongoDB
        video.setCreatedAt(new Date());
        video.setUpdatedAt(new Date());
        Video savedVideo = videoRepository.save(video);

        String storageDir = videoProperties.getStoragePath();
        String uniqueFileName = UUID.randomUUID().toString() + "_" + file.getName();
        Path storagePath = Paths.get(storageDir, uniqueFileName);

        ensureStorageDirectoryExists();
        if (!Files.exists(storagePath)) {
            Files.copy(file.toPath(), storagePath);
        }

        // Step 3: Convert video to HLS with multiple qualities
        convertVideoToHLS(savedVideo.getId(), file);

        // Step 4: Set the URL to the unique file name
        video.setUrl(uniqueFileName);
        videoRepository.save(video);

        // Step 5: Publish event to Kafka
        kafkaTemplate.send(TOPIC, "Video uploaded: " + video.getTitle());

        // Step 6: Update Redis cache
        updateRedisCache(savedVideo);

        return savedVideo;
    }

    /**
     * Load HLS playlist with rewritten absolute segment URLs.
     */
    @Transactional(readOnly = true)
    public String loadHlsPlaylistAsString(String videoId, String quality) throws IOException {
        Video video = videoRepository.findById(videoId)
                .orElseThrow(() -> new ResourceNotFoundException("Video with ID " + videoId + " not found"));

        List<String> supportedQualities = Arrays.asList("720p", "1080p", "480p", "240p");
        if (!supportedQualities.contains(quality)) {
            log.warn("Invalid quality requested: {}", quality);
            throw new IllegalArgumentException("Unsupported video quality: " + quality);
        }

        if (video.getUrl() == null || video.getUrl().isEmpty()) {
            log.warn("Video URL is missing for video ID {}", videoId);
            throw new IllegalStateException("Video source URL is missing");
        }

        Path file = Paths.get(videoProperties.getStoragePath()).resolve(videoId).resolve(quality + ".m3u8");
        if (!Files.exists(file)) {
            log.warn("HLS file not found at path: {}", file.toString());
            throw new ResourceNotFoundException("Requested HLS playlist quality not found");
        }

        // Read playlist lines and rewrite relative segment URLs to absolute controller URLs
        List<String> lines = Files.readAllLines(file);
        return lines.stream()
                .map(line -> {
                    if (line.endsWith(".ts") && !line.startsWith("#")) {
                        return "/api/videos/stream/segment/" + videoId + "/" + line;
                    }
                    return line;
                })
                .collect(Collectors.joining("\n"));
    }

    /**
     * Load a specific TS segment file.
     */
    @Transactional(readOnly = true)
    public Resource loadSegment(String videoId, String segmentName) throws IOException {
        Path file = Paths.get(videoProperties.getStoragePath()).resolve(videoId).resolve(segmentName);
        if (!Files.exists(file)) {
            log.warn("HLS TS segment not found at path: {}", file.toString());
            throw new ResourceNotFoundException("TS segment file not found");
        }
        return new UrlResource(file.toUri());
    }

    /**
     * Load raw video Resource (MP4).
     */
    @Transactional(readOnly = true)
    public Resource loadRawVideo(String videoId) throws IOException {
        Video video = videoRepository.findById(videoId)
                .orElseThrow(() -> new ResourceNotFoundException("Video with ID " + videoId + " not found"));

        if (video.getUrl() == null || video.getUrl().isEmpty()) {
            log.warn("Video URL is missing for video ID {}", videoId);
            throw new IllegalStateException("Video source URL is missing");
        }

        Path file = Paths.get(videoProperties.getStoragePath()).resolve(video.getUrl());
        if (!Files.exists(file)) {
            log.warn("Raw video file not found at path: {}", file.toString());
            throw new ResourceNotFoundException("Raw video file not found");
        }

        return new UrlResource(file.toUri());
    }

    /**
     * Converts the video to HLS with multiple qualities.
     */
    private void convertVideoToHLS(String videoId, File inputFile) throws IOException {
        validateVideoId(videoId);
        String storageDir = videoProperties.getStoragePath();
        Path outputDir = Paths.get(storageDir, videoId);

        List<String> command = new ArrayList<>();
        command.add(ffmpegProperties.getPath());
        command.add("-i");
        command.add(inputFile.getAbsolutePath());
        command.add("-filter_complex");
        command.add("[0:v]split=4[v1][v2][v3][v4];" +
                "[v1]scale=w=1280:h=720:force_original_aspect_ratio=decrease,scale=w='2*trunc(iw/2)':h='2*trunc(ih/2)'[v1out];" +
                "[v2]scale=w=1920:h=1080:force_original_aspect_ratio=decrease,scale=w='2*trunc(iw/2)':h='2*trunc(ih/2)'[v2out];" +
                "[v3]scale=w=854:h=480:force_original_aspect_ratio=decrease,scale=w='2*trunc(iw/2)':h='2*trunc(ih/2)'[v3out];" +
                "[v4]scale=w=426:h=240:force_original_aspect_ratio=decrease,scale=w='2*trunc(iw/2)':h='2*trunc(ih/2)'[v4out]");

        // Add outputs for all qualities
        addQualityOutput(command, outputDir, "720p", "[v1out]", "3000k");
        addQualityOutput(command, outputDir, "1080p", "[v2out]", "5000k");
        addQualityOutput(command, outputDir, "480p", "[v3out]", "1500k");
        addQualityOutput(command, outputDir, "240p", "[v4out]", "800k");

        log.info("Executing FFmpeg command: {}", String.join(" ", command));

        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.redirectErrorStream(true);
        Process process = processBuilder.start();

        // Read process output in a separate thread
        Thread outputReader = new Thread(() -> {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    log.debug("FFmpeg output: {}", line);
                }
            } catch (IOException e) {
                log.error("Error reading FFmpeg output", e);
            }
        });
        outputReader.start();

        try {
            int exitCode = process.waitFor();
            if (exitCode != 0) {
                throw new IOException("FFmpeg command failed with exit code: " + exitCode);
            }
        } catch (InterruptedException e) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            throw new IOException("FFmpeg process interrupted", e);
        }
    }

    private void addQualityOutput(List<String> command, Path outputDir, String quality, String mapInput, String bitrate) {
        command.addAll(Arrays.asList(
                "-map", mapInput,
                "-c:v", "libx264",
                "-b:v", bitrate,
                "-maxrate", bitrate,
                "-bufsize", String.valueOf(Integer.parseInt(bitrate.replace("k", "")) * 2) + "k",
                "-hls_time", "10",
                "-hls_playlist_type", "vod",
                "-hls_segment_filename", outputDir.resolve(quality + "_%03d.ts").toString(),
                outputDir.resolve(quality + ".m3u8").toString()
        ));
    }

    private void validateVideoFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Video file cannot be null or empty");
        }

        String contentType = file.getContentType();
        String originalFilename = file.getOriginalFilename();
        boolean hasVideoMimeType = contentType != null && contentType.startsWith("video/");
        boolean hasVideoExtension = originalFilename != null && originalFilename.matches("(?i).+\\.(mp4|mov|mkv|avi|webm|m4v)$");

        if (!hasVideoMimeType && !hasVideoExtension) {
            throw new IllegalArgumentException("Invalid file type. Only video files are allowed");
        }

        if (file.getSize() > 1000 * 1024 * 1024) { // 1000 MB
            throw new IllegalArgumentException("File size exceeds maximum limit");
        }
    }

    private void validateVideoId(String videoId) {
        if (videoId == null || videoId.isEmpty()) {
            throw new IllegalArgumentException("Invalid video ID. It cannot be null or empty.");
        }
    }

    private void ensureStorageDirectoryExists() {
        File storageDir = new File(videoProperties.getStoragePath());
        if (!storageDir.exists()) {
            if (!storageDir.mkdirs()) {
                throw new IllegalStateException("Failed to create storage directory: " + videoProperties.getStoragePath());
            }
        }
    }

    private void deleteDirectory(Path path) {
        try {
            if (Files.exists(path)) {
                Files.walk(path)
                        .sorted(Comparator.reverseOrder())
                        .forEach(p -> {
                            try {
                                Files.delete(p);
                            } catch (IOException e) {
                                log.error("Error deleting path: {}", p, e);
                            }
                        });
            }
        } catch (IOException e) {
            log.error("Error deleting directory: {}", path, e);
        }
    }

    @CachePut(value = "videos", key = "#video.userId")
    public List<Video> updateRedisCache(Video video) {
        return videoRepository.findByUserId(video.getUserId());
    }

    @Transactional(readOnly = true)
    public List<Video> getVideosByUserId(String userId) {
        log.debug("Retrieving videos for userId: {}", userId);
        return videoRepository.findByUserId(userId);
    }

    @Transactional(readOnly = true)
    public List<Video> getAllVideos() {
        log.debug("Retrieving all videos");
        return videoRepository.findAll();
    }
}
