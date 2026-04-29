package com.gameanalysis.mapper;

import com.gameanalysis.entity.Review;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface ReviewMapper {
    
    List<Review> selectByGameId(@Param("gameId") Long gameId);
    
    List<Review> selectByGameIdAndTimeRange(
            @Param("gameId") Long gameId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);
    
    Review selectById(@Param("id") Long id);
    
    Review selectByReviewId(@Param("reviewId") String reviewId, @Param("gameId") Long gameId);
    
    int insert(Review review);
    
    int insertBatch(@Param("list") List<Review> reviews);
    
    int update(Review review);
    
    int updateAnalyzedStatus(@Param("id") Long id, @Param("analyzed") Boolean analyzed);
    
    int deleteById(@Param("id") Long id);
    
    int countByGameId(@Param("gameId") Long gameId);
    
    List<Review> selectUnanalyzed(@Param("limit") int limit);
    
    List<Review> selectBySentimentType(
            @Param("gameId") Long gameId,
            @Param("sentimentType") String sentimentType);
    
    List<Review> selectByVersion(
            @Param("gameId") Long gameId,
            @Param("version") String version);
}
