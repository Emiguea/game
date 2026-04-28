package com.gameanalysis.mapper;

import com.gameanalysis.entity.Game;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface GameMapper {
    
    List<Game> selectAll();
    
    Game selectById(@Param("id") Long id);
    
    Game selectByAppId(@Param("appId") String appId);
    
    int insert(Game game);
    
    int update(Game game);
    
    int deleteById(@Param("id") Long id);
    
    List<Game> selectByPlatform(@Param("platform") String platform);
    
    List<Game> selectByNameLike(@Param("name") String name);
}
