package com.gameanalysis.controller;

import com.gameanalysis.entity.Result;
import com.gameanalysis.service.SentimentTrendService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@RestController
@RequestMapping("/api/charts")
public class ChartController {
    
    @Autowired
    private SentimentTrendService sentimentTrendService;
    
    @GetMapping("/sentiment-trend/{gameId}")
    public Result<Map<String, Object>> getSentimentTrend(
            @PathVariable Long gameId,
            @RequestParam(defaultValue = "DAY") String granularity,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime) {
        
        SentimentTrendService.TimeGranularity g = SentimentTrendService.TimeGranularity.valueOf(granularity.toUpperCase());
        
        LocalDateTime start = null;
        LocalDateTime end = null;
        
        if (startTime != null) {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            start = LocalDateTime.parse(startTime, formatter);
        }
        
        if (endTime != null) {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            end = LocalDateTime.parse(endTime, formatter);
        }
        
        Map<String, Object> trend = sentimentTrendService.getSentimentTrend(gameId, g, start, end);
        return Result.success(trend);
    }
    
    @GetMapping("/sentiment-stats/{gameId}")
    public Result<Map<String, Object>> getSentimentStats(@PathVariable Long gameId) {
        Map<String, Object> stats = sentimentTrendService.getOverallSentimentStats(gameId);
        return Result.success(stats);
    }
}
