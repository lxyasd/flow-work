package com.goat.fileupload.modules.upload.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class UploadChunk {
    private Long id;
    private String fileHash;
    private Integer idx;
    private Long size;
    private String path;
    private LocalDateTime createdAt;
}

