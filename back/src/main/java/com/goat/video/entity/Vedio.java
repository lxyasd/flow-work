package com.goat.video.entity;

import java.time.LocalDateTime;

import lombok.Data;

@Data
public class Vedio{
    private Long id;
    private String fileName;
    private String storagePath;
    private String extractFeaturesPath;
    private LocalDateTime completedAt;
    private Integer fileType;
}
