package com.example.arsu.service;

import com.example.arsu.model.Comment;
import com.example.arsu.repository.CommentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Date;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class CommentService {

    private final CommentRepository commentRepository;

    @Transactional
    public Comment addComment(Comment comment) {
        log.info("Adding comment for videoId: {} by userId: {}", comment.getVideoId(), comment.getUserId());
        comment.setCreatedAt(new Date());
        comment.setUpdatedAt(new Date());
        return commentRepository.save(comment);
    }

    @Transactional(readOnly = true)
    public List<Comment> getCommentsByVideoId(String videoId) {
        log.debug("Retrieving comments for videoId: {}", videoId);
        return commentRepository.findByVideoId(videoId);
    }
}
