package com.gameanalysis.service;

import com.gameanalysis.entity.Review;
import com.gameanalysis.entity.SentimentAnalysis;
import com.gameanalysis.entity.VersionComparison;
import com.gameanalysis.mapper.ReviewMapper;
import com.gameanalysis.mapper.SentimentAnalysisMapper;
import com.gameanalysis.mapper.VersionComparisonMapper;
import com.gameanalysis.util.HanLPUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class VersionComparisonService {
    
    @Autowired
    private ReviewMapper reviewMapper;
    
    @Autowired
    private SentimentAnalysisMapper sentimentAnalysisMapper;
    
    @Autowired
    private VersionComparisonMapper versionComparisonMapper;
    
    @Transactional
    public void analyzeVersionComparison(Long gameId) {
        log.info("开始分析游戏 {} 的版本口碑对比", gameId);
        
        List<Review> reviews = reviewMapper.selectByGameId(gameId);
        
        if (reviews.isEmpty()) {
            log.warn("游戏 {} 没有评论数据", gameId);
            return;
        }
        
        versionComparisonMapper.deleteByGameId(gameId);
        
        Map<String, List<Review>> versionReviews = new TreeMap<>();
        
        for (Review review : reviews) {
            String version = review.getVersion();
            if (version == null || version.trim().isEmpty()) {
                version = "unknown";
            }
            
            versionReviews.computeIfAbsent(version, k -> new ArrayList<>()).add(review);
        }
        
        for (Map.Entry<String, List<Review>> entry : versionReviews.entrySet()) {
            String version = entry.getKey();
            List<Review> reviewsInVersion = entry.getValue();
            
            VersionComparison comparison = analyzeSingleVersion(gameId, version, reviewsInVersion);
            if (comparison != null) {
                versionComparisonMapper.insert(comparison);
            }
        }
        
        log.info("游戏 {} 版本口碑对比分析完成，共 {} 个版本", gameId, versionReviews.size());
    }
    
    private VersionComparison analyzeSingleVersion(Long gameId, String version, List<Review> reviews) {
        if (reviews.isEmpty()) {
            return null;
        }
        
        List<Long> reviewIds = reviews.stream()
                .map(Review::getId)
                .collect(Collectors.toList());
        
        int positiveCount = 0;
        int negativeCount = 0;
        int neutralCount = 0;
        double totalSentimentScore = 0.0;
        
        Map<String, Integer> positiveKeywords = new HashMap<>();
        Map<String, Integer> negativeKeywords = new HashMap<>();
        
        for (Review review : reviews) {
            SentimentAnalysis analysis = sentimentAnalysisMapper.selectByReviewId(review.getId());
            if (analysis == null) {
                continue;
            }
            
            String sentimentType = analysis.getSentimentType();
            if ("positive".equals(sentimentType)) {
                positiveCount++;
                if (analysis.getKeywords() != null) {
                    for (String keyword : analysis.getKeywords()) {
                        positiveKeywords.put(keyword, positiveKeywords.getOrDefault(keyword, 0) + 1);
                    }
                }
            } else if ("negative".equals(sentimentType)) {
                negativeCount++;
                if (analysis.getKeywords() != null) {
                    for (String keyword : analysis.getKeywords()) {
                        negativeKeywords.put(keyword, negativeKeywords.getOrDefault(keyword, 0) + 1);
                    }
                }
            } else {
                neutralCount++;
            }
            
            totalSentimentScore += analysis.getSentimentScore();
        }
        
        int totalCount = positiveCount + negativeCount + neutralCount;
        if (totalCount == 0) {
            return null;
        }
        
        VersionComparison comparison = new VersionComparison();
        comparison.setGameId(gameId);
        comparison.setVersion(version);
        comparison.setReviewCount(totalCount);
        comparison.setPositiveRate((double) positiveCount / totalCount);
        comparison.setAvgSentimentScore(totalSentimentScore / totalCount);
        
        LocalDateTime earliestTime = reviews.stream()
                .map(Review::getReviewTime)
                .filter(Objects::nonNull)
                .min(LocalDateTime::compareTo)
                .orElse(null);
        comparison.setVersionTime(earliestTime);
        
        List<String> topPositiveKeywords = getTopKeywords(positiveKeywords, 10);
        List<String> topNegativeKeywords = getTopKeywords(negativeKeywords, 10);
        
        comparison.setTopPositiveKeywords(topPositiveKeywords);
        comparison.setTopNegativeKeywords(topNegativeKeywords);
        comparison.setCreateTime(LocalDateTime.now());
        
        return comparison;
    }
    
    private List<String> getTopKeywords(Map<String, Integer> keywords, int topN) {
        return keywords.entrySet().stream()
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .limit(topN)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }
    
    public List<VersionComparison> getVersionComparisons(Long gameId) {
        return versionComparisonMapper.selectByGameId(gameId);
    }
    
    public Map<String, Object> getVersionComparisonForChart(Long gameId) {
        List<VersionComparison> comparisons = versionComparisonMapper.selectByGameId(gameId);
        
        Map<String, Object> result = new HashMap<>();
        List<String> versions = new ArrayList<>();
        List<Double> positiveRates = new ArrayList<>();
        List<Double> avgScores = new ArrayList<>();
        List<Integer> reviewCounts = new ArrayList<>();
        
        for (VersionComparison comparison : comparisons) {
            versions.add(comparison.getVersion());
            positiveRates.add(comparison.getPositiveRate() * 100);
            avgScores.add(comparison.getAvgSentimentScore() * 100);
            reviewCounts.add(comparison.getReviewCount());
        }
        
        result.put("versions", versions);
        result.put("positiveRates", positiveRates);
        result.put("avgScores", avgScores);
        result.put("reviewCounts", reviewCounts);
        
        return result;
    }
    
    public Map<String, Object> compareTwoVersions(Long gameId, String version1, String version2) {
        VersionComparison vc1 = versionComparisonMapper.selectByGameIdAndVersion(gameId, version1);
        VersionComparison vc2 = versionComparisonMapper.selectByGameIdAndVersion(gameId, version2);
        
        if (vc1 == null || vc2 == null) {
            return null;
        }
        
        Map<String, Object> result = new HashMap<>();
        
        Map<String, Object> version1Data = new HashMap<>();
        version1Data.put("version", vc1.getVersion());
        version1Data.put("reviewCount", vc1.getReviewCount());
        version1Data.put("positiveRate", vc1.getPositiveRate());
        version1Data.put("avgSentimentScore", vc1.getAvgSentimentScore());
        version1Data.put("topPositiveKeywords", vc1.getTopPositiveKeywords());
        version1Data.put("topNegativeKeywords", vc1.getTopNegativeKeywords());
        
        Map<String, Object> version2Data = new HashMap<>();
        version2Data.put("version", vc2.getVersion());
        version2Data.put("reviewCount", vc2.getReviewCount());
        version2Data.put("positiveRate", vc2.getPositiveRate());
        version2Data.put("avgSentimentScore", vc2.getAvgSentimentScore());
        version2Data.put("topPositiveKeywords", vc2.getTopPositiveKeywords());
        version2Data.put("topNegativeKeywords", vc2.getTopNegativeKeywords());
        
        result.put("version1", version1Data);
        result.put("version2", version2Data);
        
        Map<String, Object> changes = new HashMap<>();
        changes.put("positiveRateChange", vc2.getPositiveRate() - vc1.getPositiveRate());
        changes.put("avgScoreChange", vc2.getAvgSentimentScore() - vc1.getAvgSentimentScore());
        changes.put("reviewCountChange", vc2.getReviewCount() - vc1.getReviewCount());
        
        result.put("changes", changes);
        
        return result;
    }
}
