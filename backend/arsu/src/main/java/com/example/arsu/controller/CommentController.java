package com.example.arsu.controller;

import com.example.arsu.model.Comment;
import com.example.arsu.service.CommentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/comments")
@RequiredArgsConstructor
@Slf4j
public class CommentController {

    private final CommentService commentService;

    @PostMapping("/add")
    public Comment addComment(@Valid @RequestBody Comment comment) {
        log.info("REST request to add comment for videoId: {}", comment.getVideoId());
        return commentService.addComment(comment);
    }

    @GetMapping("/video/{videoId}")
    public List<Comment> getCommentsByVideoId(@PathVariable String videoId) {
        log.info("REST request to get comments for videoId: {}", videoId);
        return commentService.getCommentsByVideoId(videoId);
    }
}
