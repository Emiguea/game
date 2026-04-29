package com.gameanalysis.entity;

import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
public class AnalysisTask implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private Long id;
    private Long gameId;
    private String taskType;
    private String taskName;
    private String status;
    private Integer progress;
    private Integer totalCount;
    private Integer processedCount;
    private String errorMessage;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private LocalDateTime createTime;
}
