package com.gameanalysis.entity;

import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
public class WordCloud implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private Long id;
    private Long gameId;
    private String word;
    private Integer frequency;
    private Double tfIdf;
    private String sentimentType;
    private LocalDateTime createTime;
}
