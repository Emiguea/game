package com.gameanalysis.controller;

import com.gameanalysis.entity.Result;
import com.gameanalysis.entity.Review;
import com.gameanalysis.entity.SentimentAnalysis;
import com.gameanalysis.mapper.ReviewMapper;
import com.gameanalysis.service.SentimentAnalysisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {
    
    @Autowired
    private ReviewMapper reviewMapper;
    
    @Autowired
    private SentimentAnalysisService sentimentAnalysisService;
    
    @GetMapping("/game/{gameId}")
    public Result<List<Review>> getReviewsByGameId(
            @PathVariable Long gameId,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime) {
        
        List<Review> reviews;
        
        if (startTime != null && endTime != null) {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            LocalDateTime start = LocalDateTime.parse(startTime, formatter);
            LocalDateTime end = LocalDateTime.parse(endTime, formatter);
            reviews = reviewMapper.selectByGameIdAndTimeRange(gameId, start, end);
        } else {
            reviews = reviewMapper.selectByGameId(gameId);
        }
        
        return Result.success(reviews);
    }
    
    @GetMapping("/{reviewId}")
    public Result<Review> getReviewById(@PathVariable Long reviewId) {
        Review review = reviewMapper.selectById(reviewId);
        if (review == null) {
            return Result.error("评论不存在");
        }
        return Result.success(review);
    }
    
    @GetMapping("/{reviewId}/sentiment")
    public Result<SentimentAnalysis> getSentimentAnalysis(@PathVariable Long reviewId) {
        SentimentAnalysis analysis = sentimentAnalysisService.getAnalysisByReviewId(reviewId);
        if (analysis == null) {
            return Result.error("情感分析结果不存在");
        }
        return Result.success(analysis);
    }
    
    @PostMapping("/{reviewId}/analyze")
    public Result<SentimentAnalysis> analyzeReview(@PathVariable Long reviewId) {
        Review review = reviewMapper.selectById(reviewId);
        if (review == null) {
            return Result.error("评论不存在");
        }
        
        sentimentAnalysisService.analyzeAndSave(review);
        SentimentAnalysis analysis = sentimentAnalysisService.getAnalysisByReviewId(reviewId);
        
        return Result.success(analysis);
    }
    
    @PostMapping("/analyze-all")
    public Result<String> analyzeAllReviews() {
        sentimentAnalysisService.analyzeAllPendingReviews();
        return Result.success("情感分析任务已启动，后台处理中...");
    }
    
    @PostMapping("/game/{gameId}/analyze")
    public Result<String> analyzeGameReviews(@PathVariable Long gameId) {
        sentimentAnalysisService.analyzeGameReviews(gameId);
        return Result.success("游戏情感分析任务已启动，后台处理中...");
    }
    
    @GetMapping("/game/{gameId}/sentiment-stats")
    public Result<SentimentStats> getSentimentStats(@PathVariable Long gameId) {
        int positive = sentimentAnalysisService.countPositiveReviews(gameId);
        int negative = sentimentAnalysisService.countNegativeReviews(gameId);
        int neutral = sentimentAnalysisService.countNeutralReviews(gameId);
        int total = positive + negative + neutral;
        
        SentimentStats stats = new SentimentStats();
        stats.setPositiveCount(positive);
        stats.setNegativeCount(negative);
        stats.setNeutralCount(neutral);
        stats.setTotalCount(total);
        
        if (total > 0) {
            stats.setPositiveRate((double) positive / total * 100);
            stats.setNegativeRate((double) negative / total * 100);
            stats.setNeutralRate((double) neutral / total * 100);
        }
        
        return Result.success(stats);
    }
    
    public static class SentimentStats {
        private int positiveCount;
        private int negativeCount;
        private int neutralCount;
        private int totalCount;
        private double positiveRate;
        private double negativeRate;
        private double neutralRate;
        
        public int getPositiveCount() {
            return positiveCount;
        }
        
        public void setPositiveCount(int positiveCount) {
            this.positiveCount = positiveCount;
        }
        
        public int getNegativeCount() {
            return negativeCount;
        }
        
        public void setNegativeCount(int negativeCount) {
            this.negativeCount = negativeCount;
        }
        
        public int getNeutralCount() {
            return neutralCount;
        }
        
        public void setNeutralCount(int neutralCount) {
            this.neutralCount = neutralCount;
        }
        
        public int getTotalCount() {
            return totalCount;
        }
        
        public void setTotalCount(int totalCount) {
            this.totalCount = totalCount;
        }
        
        public double getPositiveRate() {
            return positiveRate;
        }
        
        public void setPositiveRate(double positiveRate) {
            this.positiveRate = positiveRate;
        }
        
        public double getNegativeRate() {
            return negativeRate;
        }
        
        public void setNegativeRate(double negativeRate) {
            this.negativeRate = negativeRate;
        }
        
        public double getNeutralRate() {
            return neutralRate;
        }
        
        public void setNeutralRate(double neutralRate) {
            this.neutralRate = neutralRate;
        }
    }
}
