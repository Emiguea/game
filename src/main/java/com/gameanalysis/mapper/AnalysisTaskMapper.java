package com.gameanalysis.mapper;

import com.gameanalysis.entity.AnalysisTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AnalysisTaskMapper {
    
    AnalysisTask selectById(@Param("id") Long id);
    
    List<AnalysisTask> selectByStatus(@Param("status") String status);
    
    List<AnalysisTask> selectByGameId(@Param("gameId") Long gameId);
    
    int insert(AnalysisTask task);
    
    int update(AnalysisTask task);
    
    int updateProgress(@Param("id") Long id, @Param("progress") Integer progress, @Param("processedCount") Integer processedCount);
    
    int deleteById(@Param("id") Long id);
}
