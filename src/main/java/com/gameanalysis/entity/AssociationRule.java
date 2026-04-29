package com.gameanalysis.entity;

import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class AssociationRule implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private Long id;
    private Long gameId;
    private List<String> antecedent;
    private List<String> consequent;
    private Double support;
    private Double confidence;
    private Double lift;
    private LocalDateTime createTime;
}
