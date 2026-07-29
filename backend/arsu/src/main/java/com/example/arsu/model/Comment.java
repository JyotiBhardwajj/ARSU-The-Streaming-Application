package com.example.arsu.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import jakarta.validation.constraints.NotBlank;
import java.util.Date;

@Document(collection = "comments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Comment {
    @Id
    private String id;

    @NotBlank(message = "Video ID is required")
    private String videoId;

    @NotBlank(message = "User ID is required")
    private String userId;

    @NotBlank(message = "Comment text is required")
    private String comment;

    private Date createdAt;
    private Date updatedAt;
}
