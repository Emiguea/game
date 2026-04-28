package com.gameanalysis.entity;

import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class VersionComparison implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private Long id;
    private Long gameId;
    private String version;
    private LocalDateTime versionTime;
    private Integer reviewCount;
    private Double positiveRate;
    private Double avgSentimentScore;
    private List<String> topPositiveKeywords;
    private List<String> topNegativeKeywords;
    private LocalDateTime createTime;
}
