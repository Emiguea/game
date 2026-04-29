package com.gameanalysis.mapper;

import com.gameanalysis.entity.SentimentAnalysis;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SentimentAnalysisMapper {
    
    SentimentAnalysis selectById(@Param("id") Long id);
    
    SentimentAnalysis selectByReviewId(@Param("reviewId") Long reviewId);
    
    List<SentimentAnalysis> selectByGameId(@Param("gameId") Long gameId);
    
    int insert(SentimentAnalysis analysis);
    
    int update(SentimentAnalysis analysis);
    
    int deleteById(@Param("id") Long id);
    
    int countByGameIdAndSentiment(
            @Param("gameId") Long gameId,
            @Param("sentimentType") String sentimentType);
    
    List<SentimentAnalysis> selectByGameIdAndSentiment(
            @Param("gameId") Long gameId,
            @Param("sentimentType") String sentimentType,
            @Param("limit") int limit);
}
