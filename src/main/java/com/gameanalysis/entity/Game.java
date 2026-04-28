package com.gameanalysis.entity;

import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
public class Game implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private Long id;
    private String gameName;
    private String platform;
    private String gameUrl;
    private String appId;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
