package com.gameanalysis.mapper;

import com.gameanalysis.entity.AssociationRule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AssociationRuleMapper {
    
    List<AssociationRule> selectByGameId(@Param("gameId") Long gameId, @Param("limit") int limit);
    
    List<AssociationRule> selectByGameIdAndMinConfidence(
            @Param("gameId") Long gameId,
            @Param("minConfidence") Double minConfidence,
            @Param("limit") int limit);
    
    int insert(AssociationRule rule);
    
    int insertBatch(@Param("list") List<AssociationRule> rules);
    
    int deleteByGameId(@Param("gameId") Long gameId);
}
