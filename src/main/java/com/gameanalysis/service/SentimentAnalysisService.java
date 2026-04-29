package com.gameanalysis.service;

import com.gameanalysis.entity.Review;
import com.gameanalysis.entity.SentimentAnalysis;
import com.gameanalysis.mapper.ReviewMapper;
import com.gameanalysis.mapper.SentimentAnalysisMapper;
import com.gameanalysis.util.HanLPUtil;
import com.gameanalysis.util.SentimentDictionary;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
public class SentimentAnalysisService {
    
    @Autowired
    private ReviewMapper reviewMapper;
    
    @Autowired
    private SentimentAnalysisMapper sentimentAnalysisMapper;
    
    @Autowired
    private SentimentDictionary sentimentDictionary;
    
    public SentimentAnalysis analyzeSingleReview(Review review) {
        if (review == null || review.getContent() == null) {
            return null;
        }
        
        String content = review.getContent();
        
        List<String> words = HanLPUtil.segmentWithFilter(content);
        
        List<String> keywords = HanLPUtil.extractKeywords(words, 10);
        
        SentimentDictionary.SentimentResult result = sentimentDictionary.analyzeSentiment(words);
        
        SentimentAnalysis analysis = new SentimentAnalysis();
        analysis.setReviewId(review.getId());
        analysis.setGameId(review.getGameId());
        analysis.setSentimentType(result.getSentimentType());
        analysis.setSentimentScore(result.getSentimentScore());
        analysis.setPositiveScore(result.getPositiveScore());
        analysis.setNegativeScore(result.getNegativeScore());
        analysis.setSegmentedWords(words);
        analysis.setKeywords(keywords);
        analysis.setCreateTime(LocalDateTime.now());
        
        return analysis;
    }
    
    @Transactional
    public void analyzeAndSave(Review review) {
        SentimentAnalysis existing = sentimentAnalysisMapper.selectByReviewId(review.getId());
        if (existing != null) {
            log.debug("评论 {} 已存在情感分析结果，跳过", review.getId());
            return;
        }
        
        SentimentAnalysis analysis = analyzeSingleReview(review);
        if (analysis != null) {
            sentimentAnalysisMapper.insert(analysis);
            reviewMapper.updateAnalyzedStatus(review.getId(), true);
            log.debug("评论 {} 情感分析完成，结果: {}", review.getId(), analysis.getSentimentType());
        }
    }
    
    @Async
    public void analyzeGameReviews(Long gameId) {
        log.info("开始分析游戏 {} 的评论情感", gameId);
        
        int batchSize = 100;
        AtomicInteger totalProcessed = new AtomicInteger(0);
        
        while (true) {
            List<Review> reviews = reviewMapper.selectUnanalyzed(batchSize);
            if (reviews.isEmpty()) {
                break;
            }
            
            for (Review review : reviews) {
                if (review.getGameId().equals(gameId)) {
                    analyzeAndSave(review);
                    totalProcessed.incrementAndGet();
                }
            }
            
            log.info("已处理 {} 条评论", totalProcessed.get());
        }
        
        log.info("游戏 {} 情感分析完成，共处理 {} 条评论", gameId, totalProcessed.get());
    }
    
    @Async
    public void analyzeAllPendingReviews() {
        log.info("开始分析所有待处理的评论");
        
        int batchSize = 100;
        AtomicInteger totalProcessed = new AtomicInteger(0);
        
        while (true) {
            List<Review> reviews = reviewMapper.selectUnanalyzed(batchSize);
            if (reviews.isEmpty()) {
                break;
            }
            
            for (Review review : reviews) {
                analyzeAndSave(review);
                totalProcessed.incrementAndGet();
            }
            
            log.info("已处理 {} 条评论", totalProcessed.get());
        }
        
        log.info("情感分析完成，共处理 {} 条评论", totalProcessed.get());
    }
    
    public SentimentAnalysis getAnalysisByReviewId(Long reviewId) {
        return sentimentAnalysisMapper.selectByReviewId(reviewId);
    }
    
    public List<SentimentAnalysis> getAnalysisByGameId(Long gameId) {
        return sentimentAnalysisMapper.selectByGameId(gameId);
    }
    
    public int countPositiveReviews(Long gameId) {
        return sentimentAnalysisMapper.countByGameIdAndSentiment(gameId, "positive");
    }
    
    public int countNegativeReviews(Long gameId) {
        return sentimentAnalysisMapper.countByGameIdAndSentiment(gameId, "negative");
    }
    
    public int countNeutralReviews(Long gameId) {
        return sentimentAnalysisMapper.countByGameIdAndSentiment(gameId, "neutral");
    }
}
