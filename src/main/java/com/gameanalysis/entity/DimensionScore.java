package com.gameanalysis.entity;

import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
public class DimensionScore implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private Long id;
    private Long gameId;
    private String dimensionType;
    private String dimensionName;
    private Double avgScore;
    private Integer reviewCount;
    private Integer positiveCount;
    private Integer negativeCount;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
