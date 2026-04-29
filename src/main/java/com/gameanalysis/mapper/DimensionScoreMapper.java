package com.gameanalysis.mapper;

import com.gameanalysis.entity.DimensionScore;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface DimensionScoreMapper {
    
    List<DimensionScore> selectByGameId(@Param("gameId") Long gameId);
    
    DimensionScore selectByGameIdAndDimension(
            @Param("gameId") Long gameId,
            @Param("dimensionType") String dimensionType);
    
    int insert(DimensionScore score);
    
    int update(DimensionScore score);
    
    int insertOrUpdate(DimensionScore score);
    
    int deleteByGameId(@Param("gameId") Long gameId);
}
