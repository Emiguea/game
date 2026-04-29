package com.gameanalysis.entity;

import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class SentimentAnalysis implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private Long id;
    private Long reviewId;
    private Long gameId;
    private String sentimentType;
    private Double sentimentScore;
    private Double positiveScore;
    private Double negativeScore;
    private List<String> segmentedWords;
    private List<String> keywords;
    private LocalDateTime createTime;
}
