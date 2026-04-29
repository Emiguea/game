package com.gameanalysis.service;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.gameanalysis.entity.Game;
import com.gameanalysis.entity.Review;
import com.gameanalysis.mapper.GameMapper;
import com.gameanalysis.mapper.ReviewMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
public class ReviewCrawlerService {
    
    @Autowired
    private GameMapper gameMapper;
    
    @Autowired
    private ReviewMapper reviewMapper;
    
    private static final String STEAM_REVIEWS_URL = "https://store.steampowered.com/appreviews/";
    private static final String TAPTAP_REVIEWS_URL = "https://www.taptap.cn/web-api/v1/review/list-by-game";
    
    @Transactional
    public Game registerGame(String gameName, String platform, String appId, String gameUrl) {
        Game existing = gameMapper.selectByAppId(appId);
        if (existing != null) {
            log.info("游戏已存在: {} - {}", gameName, appId);
            return existing;
        }
        
        Game game = new Game();
        game.setGameName(gameName);
        game.setPlatform(platform);
        game.setAppId(appId);
        game.setGameUrl(gameUrl);
        game.setCreateTime(LocalDateTime.now());
        game.setUpdateTime(LocalDateTime.now());
        
        gameMapper.insert(game);
        log.info("游戏注册成功: {} - {}", gameName, appId);
        
        return game;
    }
    
    @Async
    public void crawlSteamReviews(Long gameId, String appId, int maxReviews) {
        log.info("开始爬取Steam游戏 {} (appId: {}) 的评论", gameId, appId);
        
        String cursor = "*";
        int batchSize = 100;
        int totalCrawled = 0;
        Set<String> processedReviewIds = new HashSet<>();
        
        while (totalCrawled < maxReviews) {
            String encodedCursor = "";
            try {
                encodedCursor = java.net.URLEncoder.encode(cursor, "UTF-8");
            } catch (Exception e) {
                log.error("URL编码cursor失败: {}", e.getMessage());
                break;
            }
            
            String url = STEAM_REVIEWS_URL + appId + 
                    "?json=1&filter=all&language=schinese&day_range=365&cursor=" + encodedCursor + 
                    "&review_type=all&purchase_type=all&num_per_page=" + batchSize;
            
            try {
                HttpResponse response = HttpRequest.get(url)
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                        .timeout(30000)
                        .execute();
                
                if (!response.isOk()) {
                    log.error("Steam API请求失败: {}", response.getStatus());
                    break;
                }
                
                JSONObject json = JSONUtil.parseObj(response.body());
                
                if (!json.getBool("success", false)) {
                    log.error("Steam API返回失败");
                    break;
                }
                
                JSONArray reviews = json.getJSONArray("reviews");
                if (reviews == null || reviews.isEmpty()) {
                    log.info("没有更多评论，停止爬取");
                    break;
                }
                
                List<Review> reviewList = new ArrayList<>();
                
                for (int i = 0; i < reviews.size() && totalCrawled < maxReviews; i++) {
                    JSONObject reviewJson = reviews.getJSONObject(i);
                    Review review = parseSteamReview(gameId, reviewJson);
                    if (review != null) {
                        Review existing = reviewMapper.selectByReviewId(review.getReviewId(), gameId);
                        if (existing == null) {
                            reviewList.add(review);
                        }
                        totalCrawled++;
                    }
                }
                
                if (!reviewList.isEmpty()) {
                    reviewMapper.insertBatch(reviewList);
                    log.info("批量插入 {} 条评论", reviewList.size());
                }
                
                String cursorStr = json.getStr("cursor");
                if (cursorStr == null || cursorStr.isEmpty() || "*".equals(cursorStr)) {
                    log.info("没有更多游标，停止爬取");
                    break;
                }
                
                if (cursorStr.equals(cursor)) {
                    log.info("游标未变化，停止爬取以避免无限循环");
                    break;
                }
                
                cursor = cursorStr;
                
                Thread.sleep(1000);
                
            } catch (Exception e) {
                log.error("爬取Steam评论失败: {}", e.getMessage(), e);
                break;
            }
        }
        
        log.info("Steam评论爬取完成，共爬取 {} 条", totalCrawled);
    }
    
    private Review parseSteamReview(Long gameId, JSONObject json) {
        try {
            Review review = new Review();
            review.setGameId(gameId);
            
            String reviewId = json.getStr("recommendationid");
            review.setReviewId(reviewId);
            
            JSONObject author = json.getJSONObject("author");
            if (author != null) {
                review.setUserName(author.getStr("personaname"));
                review.setPlaytimeForever(author.getInt("playtime_forever", 0));
                review.setPlaytimeAtReview(author.getInt("playtime_at_review", 0));
            }
            
            review.setContent(json.getStr("review"));
            review.setRecommended(json.getBool("voted_up"));
            
            long timestampCreated = json.getLong("timestamp_created", 0);
            if (timestampCreated > 0) {
                review.setReviewTime(LocalDateTime.ofEpochSecond(timestampCreated, 0, ZoneOffset.ofHours(8)));
            }
            
            long timestampUpdated = json.getLong("timestamp_updated", 0);
            if (timestampUpdated > 0) {
                review.setLastPlayed(LocalDateTime.ofEpochSecond(timestampUpdated, 0, ZoneOffset.ofHours(8)));
            }
            
            review.setHelpfulCount(json.getInt("votes_up", 0));
            review.setFunnyCount(json.getInt("votes_funny", 0));
            review.setCommentCount(json.getInt("comment_count", 0));
            
            review.setLanguage("zh-CN");
            review.setSourcePlatform("Steam");
            review.setIsAnalyzed(false);
            review.setCreateTime(LocalDateTime.now());
            
            return review;
        } catch (Exception e) {
            log.error("解析Steam评论失败: {}", e.getMessage());
            return null;
        }
    }
    
    @Async
    public void crawlTapTapReviews(Long gameId, String appId, int maxReviews) {
        log.info("开始爬取TapTap游戏 {} (appId: {}) 的评论", gameId, appId);
        
        int page = 1;
        int batchSize = 20;
        int totalCrawled = 0;
        
        while (totalCrawled < maxReviews) {
            try {
                String url = TAPTAP_REVIEWS_URL + 
                        "?game_id=" + appId + 
                        "&limit=" + batchSize + 
                        "&from=" + ((page - 1) * batchSize) +
                        "&sort=hot";
                
                HttpResponse response = HttpRequest.get(url)
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                        .header("Referer", "https://www.taptap.cn/")
                        .timeout(30000)
                        .execute();
                
                if (!response.isOk()) {
                    log.error("TapTap API请求失败: {}", response.getStatus());
                    break;
                }
                
                JSONObject json = JSONUtil.parseObj(response.body());
                
                if (json.getInt("code", -1) != 0) {
                    log.error("TapTap API返回失败: {}", json.getStr("message"));
                    break;
                }
                
                JSONObject data = json.getJSONObject("data");
                if (data == null) {
                    break;
                }
                
                JSONArray list = data.getJSONArray("list");
                if (list == null || list.isEmpty()) {
                    log.info("没有更多评论，停止爬取");
                    break;
                }
                
                List<Review> reviewList = new ArrayList<>();
                
                for (int i = 0; i < list.size() && totalCrawled < maxReviews; i++) {
                    JSONObject reviewJson = list.getJSONObject(i);
                    Review review = parseTapTapReview(gameId, reviewJson);
                    if (review != null) {
                        Review existing = reviewMapper.selectByReviewId(review.getReviewId(), gameId);
                        if (existing == null) {
                            reviewList.add(review);
                        }
                        totalCrawled++;
                    }
                }
                
                if (!reviewList.isEmpty()) {
                    reviewMapper.insertBatch(reviewList);
                    log.info("批量插入 {} 条评论", reviewList.size());
                }
                
                page++;
                
                Thread.sleep(1000);
                
            } catch (Exception e) {
                log.error("爬取TapTap评论失败: {}", e.getMessage(), e);
                break;
            }
        }
        
        log.info("TapTap评论爬取完成，共爬取 {} 条", totalCrawled);
    }
    
    private Review parseTapTapReview(Long gameId, JSONObject json) {
        try {
            Review review = new Review();
            review.setGameId(gameId);
            
            review.setReviewId(json.getStr("id"));
            
            JSONObject author = json.getJSONObject("author");
            if (author != null) {
                review.setUserName(author.getStr("name"));
            }
            
            JSONObject contents = json.getJSONObject("contents");
            if (contents != null) {
                review.setContent(contents.getStr("text"));
            }
            
            int score = json.getInt("score", 0);
            review.setOriginalScore(score);
            review.setRecommended(score >= 3);
            
            String updatedAt = json.getStr("updated_at");
            if (updatedAt != null) {
                review.setReviewTime(LocalDateTime.parse(updatedAt.substring(0, 19)));
            }
            
            review.setHelpfulCount(json.getInt("ups", 0));
            review.setCommentCount(json.getInt("comments_count", 0));
            
            review.setLanguage("zh-CN");
            review.setSourcePlatform("TapTap");
            review.setIsAnalyzed(false);
            review.setCreateTime(LocalDateTime.now());
            
            return review;
        } catch (Exception e) {
            log.error("解析TapTap评论失败: {}", e.getMessage());
            return null;
        }
    }
    
    public List<Game> getAllGames() {
        return gameMapper.selectAll();
    }
    
    public Game getGameById(Long gameId) {
        return gameMapper.selectById(gameId);
    }
    
    public int getReviewCount(Long gameId) {
        return reviewMapper.countByGameId(gameId);
    }
}
