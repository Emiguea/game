package com.gameanalysis.entity;

import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class NegativeReviewCluster implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private Long id;
    private Long gameId;
    private Integer clusterId;
    private String clusterName;
    private Integer reviewCount;
    private List<String> topKeywords;
    private List<String> exampleReviews;
    private LocalDateTime createTime;
}
