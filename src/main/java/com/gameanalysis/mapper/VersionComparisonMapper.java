package com.gameanalysis.mapper;

import com.gameanalysis.entity.VersionComparison;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface VersionComparisonMapper {
    
    List<VersionComparison> selectByGameId(@Param("gameId") Long gameId);
    
    VersionComparison selectByGameIdAndVersion(
            @Param("gameId") Long gameId,
            @Param("version") String version);
    
    int insert(VersionComparison comparison);
    
    int update(VersionComparison comparison);
    
    int deleteByGameId(@Param("gameId") Long gameId);
}
