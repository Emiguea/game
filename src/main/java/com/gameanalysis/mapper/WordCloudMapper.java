package com.gameanalysis.mapper;

import com.gameanalysis.entity.WordCloud;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface WordCloudMapper {
    
    List<WordCloud> selectByGameId(@Param("gameId") Long gameId, @Param("limit") int limit);
    
    List<WordCloud> selectByGameIdAndSentiment(
            @Param("gameId") Long gameId,
            @Param("sentimentType") String sentimentType,
            @Param("limit") int limit);
    
    int insert(WordCloud wordCloud);
    
    int insertBatch(@Param("list") List<WordCloud> wordClouds);
    
    int deleteByGameId(@Param("gameId") Long gameId);
}
