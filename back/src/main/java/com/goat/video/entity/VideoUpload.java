package com.goat.video.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class VideoUpload {
    private Long id;
    private String fileMd5;
    private String fileName;
    private Long fileSize;
    private Integer chunkSize;
    private Integer totalChunks;
    private Integer status;
    private String storagePath;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime completedAt;
}
