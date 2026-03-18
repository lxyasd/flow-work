package com.goat.video.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ModelFlow {
    private Long id;
    private String modelName;
    private LocalDateTime updatedAt;
    private Integer modelLoading;
}
