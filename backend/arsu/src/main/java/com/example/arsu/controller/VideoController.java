package com.example.arsu.controller;

import com.example.arsu.model.Video;
import com.example.arsu.service.VideoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/videos")
@RequiredArgsConstructor
@Slf4j
public class VideoController {

    private final VideoService videoService;

    /**
     * Upload video API.
     */
    @PostMapping("/upload")
    public ResponseEntity<Video> uploadVideo(
            @RequestParam("title") String title,
            @RequestParam("description") String description,
            @RequestParam("file") MultipartFile multipartFile) throws IOException {
        log.info("REST request to upload video: {}", title);
        
        Video video = new Video();
        video.setTitle(title);
        video.setDescription(description);
        video.setUserId("default"); // Set default user ID

        Video savedVideo = videoService.uploadVideo(video, multipartFile);
        return ResponseEntity.ok(savedVideo);
    }

    /**
     * Get videos by user ID.
     */
    @GetMapping("/user/{userId}")
    public List<Video> getVideosByUserId(@PathVariable String userId) {
        log.info("REST request to get videos for userId: {}", userId);
        return videoService.getVideosByUserId(userId);
    }

    /**
     * Get all videos.
     */
    @GetMapping("/all")
    public ResponseEntity<List<Video>> getAllVideos() {
        log.info("REST request to get all videos");
        List<Video> videos = videoService.getAllVideos();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(videos);
    }

    /**
     * Stream video in HLS format (returns the rewritten playlist).
     */
    @GetMapping("/stream/{videoId}")
    public ResponseEntity<String> streamVideo(
            @PathVariable String videoId,
            @RequestParam String quality) throws IOException {
        log.info("REST request to stream videoId: {} with quality: {}", videoId, quality);
        String playlistContent = videoService.loadHlsPlaylistAsString(videoId, quality);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, "application/vnd.apple.mpegurl")
                .body(playlistContent);
    }

    /**
     * Serve HLS TS segment files.
     */
    @GetMapping("/stream/segment/{videoId}/{segmentName}")
    public ResponseEntity<Resource> streamSegment(
            @PathVariable String videoId,
            @PathVariable String segmentName) throws IOException {
        log.debug("REST request to get TS segment: {} for videoId: {}", segmentName, videoId);
        Resource resource = videoService.loadSegment(videoId, segmentName);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, "video/mp2t")
                .body(resource);
    }

    /**
     * Stream raw video file (MP4).
     */
    @GetMapping("/stream-raw/{videoId}")
    public ResponseEntity<Resource> streamRawVideo(@PathVariable String videoId) throws IOException {
        log.info("REST request to stream raw videoId: {}", videoId);
        Resource resource = videoService.loadRawVideo(videoId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, "video/mp4")
                .body(resource);
    }
}
