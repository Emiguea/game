package com.gameanalysis.entity;

import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
public class Review implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private Long id;
    private Long gameId;
    private String reviewId;
    private String userName;
    private String userUrl;
    private String content;
    private Integer originalScore;
    private Boolean recommended;
    private Integer playtimeForever;
    private Integer playtimeAtReview;
    private LocalDateTime reviewTime;
    private LocalDateTime lastPlayed;
    private Integer helpfulCount;
    private Integer funnyCount;
    private Integer commentCount;
    private String language;
    private String sourcePlatform;
    private String version;
    private Boolean isAnalyzed;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
