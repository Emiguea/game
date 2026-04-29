package com.gameanalysis.controller;

import com.gameanalysis.entity.Game;
import com.gameanalysis.entity.Result;
import com.gameanalysis.service.ReviewCrawlerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/games")
public class GameController {
    
    @Autowired
    private ReviewCrawlerService reviewCrawlerService;
    
    @GetMapping
    public Result<List<Game>> getAllGames() {
        List<Game> games = reviewCrawlerService.getAllGames();
        return Result.success(games);
    }
    
    @GetMapping("/{gameId}")
    public Result<Game> getGameById(@PathVariable Long gameId) {
        Game game = reviewCrawlerService.getGameById(gameId);
        if (game == null) {
            return Result.error("游戏不存在");
        }
        return Result.success(game);
    }
    
    @PostMapping("/register")
    public Result<Game> registerGame(
            @RequestParam String gameName,
            @RequestParam String platform,
            @RequestParam String appId,
            @RequestParam(required = false) String gameUrl) {
        try {
            Game game = reviewCrawlerService.registerGame(gameName, platform, appId, gameUrl);
            return Result.success(game);
        } catch (Exception e) {
            return Result.error("注册游戏失败: " + e.getMessage());
        }
    }
    
    @PostMapping("/{gameId}/crawl")
    public Result<String> crawlReviews(
            @PathVariable Long gameId,
            @RequestParam(defaultValue = "1000") int maxReviews) {
        Game game = reviewCrawlerService.getGameById(gameId);
        if (game == null) {
            return Result.error("游戏不存在");
        }
        
        String platform = game.getPlatform();
        String appId = game.getAppId();
        
        if ("Steam".equalsIgnoreCase(platform)) {
            reviewCrawlerService.crawlSteamReviews(gameId, appId, maxReviews);
        } else if ("TapTap".equalsIgnoreCase(platform)) {
            reviewCrawlerService.crawlTapTapReviews(gameId, appId, maxReviews);
        } else {
            return Result.error("不支持的平台: " + platform);
        }
        
        return Result.success("爬取任务已启动，后台处理中...");
    }
    
    @GetMapping("/{gameId}/review-count")
    public Result<Integer> getReviewCount(@PathVariable Long gameId) {
        int count = reviewCrawlerService.getReviewCount(gameId);
        return Result.success(count);
    }
}
