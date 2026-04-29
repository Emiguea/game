package com.gameanalysis.service;

import com.gameanalysis.entity.SentimentAnalysis;
import com.gameanalysis.mapper.SentimentAnalysisMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Slf4j
@Service
public class SentimentTrendService {
    
    @Autowired
    private SentimentAnalysisMapper sentimentAnalysisMapper;
    
    public enum TimeGranularity {
        DAY,
        WEEK,
        MONTH
    }
    
    public Map<String, Object> getSentimentTrend(Long gameId, TimeGranularity granularity, 
                                                    LocalDateTime startTime, LocalDateTime endTime) {
        List<SentimentAnalysis> analyses = sentimentAnalysisMapper.selectByGameId(gameId);
        
        if (analyses.isEmpty()) {
            return Collections.emptyMap();
        }
        
        Map<String, TimeBucket> buckets = new LinkedHashMap<>();
        
        for (SentimentAnalysis analysis : analyses) {
            String bucketKey = getBucketKey(analysis.getCreateTime(), granularity);
            
            TimeBucket bucket = buckets.computeIfAbsent(bucketKey, k -> new TimeBucket());
            bucket.incrementTotal();
            
            String sentimentType = analysis.getSentimentType();
            if ("positive".equals(sentimentType)) {
                bucket.incrementPositive();
            } else if ("negative".equals(sentimentType)) {
                bucket.incrementNegative();
            } else {
                bucket.incrementNeutral();
            }
            
            bucket.addSentimentScore(analysis.getSentimentScore());
        }
        
        List<String> labels = new ArrayList<>();
        List<Integer> positiveCounts = new ArrayList<>();
        List<Integer> negativeCounts = new ArrayList<>();
        List<Integer> neutralCounts = new ArrayList<>();
        List<Double> avgScores = new ArrayList<>();
        List<Double> positiveRates = new ArrayList<>();
        
        for (Map.Entry<String, TimeBucket> entry : buckets.entrySet()) {
            labels.add(entry.getKey());
            TimeBucket bucket = entry.getValue();
            
            positiveCounts.add(bucket.getPositiveCount());
            negativeCounts.add(bucket.getNegativeCount());
            neutralCounts.add(bucket.getNeutralCount());
            avgScores.add(bucket.getAvgScore());
            
            int total = bucket.getTotalCount();
            if (total > 0) {
                positiveRates.add((double) bucket.getPositiveCount() / total * 100);
            } else {
                positiveRates.add(0.0);
            }
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("labels", labels);
        result.put("positiveCounts", positiveCounts);
        result.put("negativeCounts", negativeCounts);
        result.put("neutralCounts", neutralCounts);
        result.put("avgScores", avgScores);
        result.put("positiveRates", positiveRates);
        
        return result;
    }
    
    private String getBucketKey(LocalDateTime time, TimeGranularity granularity) {
        if (time == null) {
            return "unknown";
        }
        
        DateTimeFormatter formatter;
        switch (granularity) {
            case DAY:
                formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
                break;
            case WEEK:
                formatter = DateTimeFormatter.ofPattern("yyyy-'W'ww");
                break;
            case MONTH:
                formatter = DateTimeFormatter.ofPattern("yyyy-MM");
                break;
            default:
                formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        }
        
        return time.format(formatter);
    }
    
    public Map<String, Object> getOverallSentimentStats(Long gameId) {
        int positiveCount = sentimentAnalysisMapper.countByGameIdAndSentiment(gameId, "positive");
        int negativeCount = sentimentAnalysisMapper.countByGameIdAndSentiment(gameId, "negative");
        int neutralCount = sentimentAnalysisMapper.countByGameIdAndSentiment(gameId, "neutral");
        
        int total = positiveCount + negativeCount + neutralCount;
        
        Map<String, Object> stats = new HashMap<>();
        stats.put("positiveCount", positiveCount);
        stats.put("negativeCount", negativeCount);
        stats.put("neutralCount", neutralCount);
        stats.put("totalCount", total);
        
        if (total > 0) {
            stats.put("positiveRate", (double) positiveCount / total * 100);
            stats.put("negativeRate", (double) negativeCount / total * 100);
            stats.put("neutralRate", (double) neutralCount / total * 100);
        } else {
            stats.put("positiveRate", 0.0);
            stats.put("negativeRate", 0.0);
            stats.put("neutralRate", 0.0);
        }
        
        return stats;
    }
    
    private static class TimeBucket {
        private int totalCount = 0;
        private int positiveCount = 0;
        private int negativeCount = 0;
        private int neutralCount = 0;
        private double totalScore = 0.0;
        
        public void incrementTotal() {
            totalCount++;
        }
        
        public void incrementPositive() {
            positiveCount++;
        }
        
        public void incrementNegative() {
            negativeCount++;
        }
        
        public void incrementNeutral() {
            neutralCount++;
        }
        
        public void addSentimentScore(double score) {
            totalScore += score;
        }
        
        public int getTotalCount() {
            return totalCount;
        }
        
        public int getPositiveCount() {
            return positiveCount;
        }
        
        public int getNegativeCount() {
            return negativeCount;
        }
        
        public int getNeutralCount() {
            return neutralCount;
        }
        
        public double getAvgScore() {
            return totalCount > 0 ? totalScore / totalCount : 0.0;
        }
    }
}
