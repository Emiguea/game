package com.gameanalysis.mapper;

import com.gameanalysis.entity.NegativeReviewCluster;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface NegativeReviewClusterMapper {
    
    List<NegativeReviewCluster> selectByGameId(@Param("gameId") Long gameId);
    
    int insert(NegativeReviewCluster cluster);
    
    int insertBatch(@Param("list") List<NegativeReviewCluster> clusters);
    
    int deleteByGameId(@Param("gameId") Long gameId);
}
