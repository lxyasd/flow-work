package com.goat.fileupload.modules.upload.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class UploadTask {
    private Long id;
    private String fileHash;
    private String fileName;
    private Integer totalChunks;
    private Integer status;
    private String storagePath;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime completedAt;
}

