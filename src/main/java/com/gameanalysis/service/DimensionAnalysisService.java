package com.gameanalysis.service;

import com.gameanalysis.entity.DimensionScore;
import com.gameanalysis.entity.Review;
import com.gameanalysis.entity.SentimentAnalysis;
import com.gameanalysis.mapper.DimensionScoreMapper;
import com.gameanalysis.mapper.ReviewMapper;
import com.gameanalysis.mapper.SentimentAnalysisMapper;
import com.gameanalysis.util.HanLPUtil;
import com.gameanalysis.util.SentimentDictionary;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
public class DimensionAnalysisService {
    
    @Autowired
    private ReviewMapper reviewMapper;
    
    @Autowired
    private SentimentAnalysisMapper sentimentAnalysisMapper;
    
    @Autowired
    private DimensionScoreMapper dimensionScoreMapper;
    
    @Autowired
    private SentimentDictionary sentimentDictionary;
    
    private static final Map<String, String> DIMENSION_KEYWORDS = new HashMap<>();
    
    static {
        DIMENSION_KEYWORDS.put("画面", "graphics");
        DIMENSION_KEYWORDS.put("画质", "graphics");
        DIMENSION_KEYWORDS.put("图形", "graphics");
        DIMENSION_KEYWORDS.put("画面感", "graphics");
        DIMENSION_KEYWORDS.put("画面质量", "graphics");
        DIMENSION_KEYWORDS.put("光影", "graphics");
        DIMENSION_KEYWORDS.put("特效", "graphics");
        DIMENSION_KEYWORDS.put("渲染", "graphics");
        DIMENSION_KEYWORDS.put("建模", "graphics");
        DIMENSION_KEYWORDS.put("贴图", "graphics");
        DIMENSION_KEYWORDS.put("材质", "graphics");
        
        DIMENSION_KEYWORDS.put("剧情", "plot");
        DIMENSION_KEYWORDS.put("故事", "plot");
        DIMENSION_KEYWORDS.put("剧本", "plot");
        DIMENSION_KEYWORDS.put("叙事", "plot");
        DIMENSION_KEYWORDS.put("情节", "plot");
        DIMENSION_KEYWORDS.put("主线", "plot");
        DIMENSION_KEYWORDS.put("支线", "plot");
        DIMENSION_KEYWORDS.put("角色", "plot");
        DIMENSION_KEYWORDS.put("人物", "plot");
        DIMENSION_KEYWORDS.put("世界观", "plot");
        DIMENSION_KEYWORDS.put("背景", "plot");
        
        DIMENSION_KEYWORDS.put("优化", "optimization");
        DIMENSION_KEYWORDS.put("性能", "optimization");
        DIMENSION_KEYWORDS.put("流畅", "optimization");
        DIMENSION_KEYWORDS.put("卡顿", "optimization");
        DIMENSION_KEYWORDS.put("掉帧", "optimization");
        DIMENSION_KEYWORDS.put("闪退", "optimization");
        DIMENSION_KEYWORDS.put("崩溃", "optimization");
        DIMENSION_KEYWORDS.put("加载", "optimization");
        DIMENSION_KEYWORDS.put("配置", "optimization");
        DIMENSION_KEYWORDS.put("要求", "optimization");
        DIMENSION_KEYWORDS.put("占用", "optimization");
        DIMENSION_KEYWORDS.put("内存", "optimization");
        DIMENSION_KEYWORDS.put("显存", "optimization");
        
        DIMENSION_KEYWORDS.put("操作", "control");
        DIMENSION_KEYWORDS.put("手感", "control");
        DIMENSION_KEYWORDS.put("操控", "control");
        DIMENSION_KEYWORDS.put("控制", "control");
        DIMENSION_KEYWORDS.put("键位", "control");
        DIMENSION_KEYWORDS.put("按键", "control");
        DIMENSION_KEYWORDS.put("鼠标", "control");
        DIMENSION_KEYWORDS.put("手柄", "control");
        DIMENSION_KEYWORDS.put("灵敏度", "control");
        DIMENSION_KEYWORDS.put("响应", "control");
        
        DIMENSION_KEYWORDS.put("音效", "sound");
        DIMENSION_KEYWORDS.put("音乐", "sound");
        DIMENSION_KEYWORDS.put("声音", "sound");
        DIMENSION_KEYWORDS.put("配音", "sound");
        DIMENSION_KEYWORDS.put("语音", "sound");
        DIMENSION_KEYWORDS.put("bgm", "sound");
        DIMENSION_KEYWORDS.put("BGM", "sound");
        DIMENSION_KEYWORDS.put("配乐", "sound");
        DIMENSION_KEYWORDS.put("音效", "sound");
    }
    
    private static final Map<String, String> DIMENSION_NAMES = new HashMap<>();
    
    static {
        DIMENSION_NAMES.put("graphics", "画面");
        DIMENSION_NAMES.put("plot", "剧情");
        DIMENSION_NAMES.put("optimization", "优化");
        DIMENSION_NAMES.put("control", "操作");
        DIMENSION_NAMES.put("sound", "音效");
    }
    
    @Transactional
    public void analyzeDimensions(Long gameId) {
        log.info("开始分析游戏 {} 的多维度评分", gameId);
        
        List<Review> reviews = reviewMapper.selectByGameId(gameId);
        
        if (reviews.isEmpty()) {
            log.warn("游戏 {} 没有评论数据", gameId);
            return;
        }
        
        dimensionScoreMapper.deleteByGameId(gameId);
        
        Map<String, DimensionScore> dimensionScores = new HashMap<>();
        
        for (String dimensionType : DIMENSION_NAMES.keySet()) {
            DimensionScore score = new DimensionScore();
            score.setGameId(gameId);
            score.setDimensionType(dimensionType);
            score.setDimensionName(DIMENSION_NAMES.get(dimensionType));
            score.setAvgScore(0.0);
            score.setReviewCount(0);
            score.setPositiveCount(0);
            score.setNegativeCount(0);
            score.setCreateTime(LocalDateTime.now());
            score.setUpdateTime(LocalDateTime.now());
            dimensionScores.put(dimensionType, score);
        }
        
        for (Review review : reviews) {
            if (review.getContent() == null || review.getContent().trim().isEmpty()) {
                continue;
            }
            
            String content = review.getContent();
            List<String> words = HanLPUtil.segmentWithFilter(content);
            
            Map<String, DimensionContext> dimensionContexts = extractDimensionContexts(words);
            
            for (Map.Entry<String, DimensionContext> entry : dimensionContexts.entrySet()) {
                String dimensionType = entry.getKey();
                DimensionContext context = entry.getValue();
                
                SentimentDictionary.SentimentResult result = sentimentDictionary.analyzeSentiment(context.getRelatedWords());
                
                DimensionScore score = dimensionScores.get(dimensionType);
                if (score != null) {
                    score.setReviewCount(score.getReviewCount() + 1);
                    
                    double currentTotal = score.getAvgScore() * (score.getReviewCount() - 1);
                    score.setAvgScore((currentTotal + result.getSentimentScore()) / score.getReviewCount());
                    
                    if ("positive".equals(result.getSentimentType())) {
                        score.setPositiveCount(score.getPositiveCount() + 1);
                    } else if ("negative".equals(result.getSentimentType())) {
                        score.setNegativeCount(score.getNegativeCount() + 1);
                    }
                }
            }
        }
        
        for (DimensionScore score : dimensionScores.values()) {
            if (score.getReviewCount() > 0) {
                dimensionScoreMapper.insert(score);
            }
        }
        
        log.info("游戏 {} 多维度评分分析完成", gameId);
    }
    
    private Map<String, DimensionContext> extractDimensionContexts(List<String> words) {
        Map<String, DimensionContext> contexts = new HashMap<>();
        
        for (int i = 0; i < words.size(); i++) {
            String word = words.get(i);
            String dimensionType = DIMENSION_KEYWORDS.get(word);
            
            if (dimensionType != null) {
                int start = Math.max(0, i - 3);
                int end = Math.min(words.size(), i + 4);
                
                List<String> relatedWords = new ArrayList<>();
                for (int j = start; j < end; j++) {
                    relatedWords.add(words.get(j));
                }
                
                DimensionContext context = contexts.get(dimensionType);
                if (context == null) {
                    context = new DimensionContext();
                    context.setDimensionType(dimensionType);
                    contexts.put(dimensionType, context);
                }
                context.getRelatedWords().addAll(relatedWords);
            }
        }
        
        return contexts;
    }
    
    public List<DimensionScore> getDimensionScores(Long gameId) {
        return dimensionScoreMapper.selectByGameId(gameId);
    }
    
    public Map<String, Object> getDimensionScoresForChart(Long gameId) {
        List<DimensionScore> scores = dimensionScoreMapper.selectByGameId(gameId);
        
        Map<String, Object> result = new HashMap<>();
        List<String> dimensions = new ArrayList<>();
        List<Double> avgScores = new ArrayList<>();
        List<Integer> positiveCounts = new ArrayList<>();
        List<Integer> negativeCounts = new ArrayList<>();
        
        for (DimensionScore score : scores) {
            dimensions.add(score.getDimensionName());
            avgScores.add(score.getAvgScore() * 100);
            positiveCounts.add(score.getPositiveCount());
            negativeCounts.add(score.getNegativeCount());
        }
        
        result.put("dimensions", dimensions);
        result.put("avgScores", avgScores);
        result.put("positiveCounts", positiveCounts);
        result.put("negativeCounts", negativeCounts);
        
        return result;
    }
    
    private static class DimensionContext {
        private String dimensionType;
        private List<String> relatedWords = new ArrayList<>();
        
        public String getDimensionType() {
            return dimensionType;
        }
        
        public void setDimensionType(String dimensionType) {
            this.dimensionType = dimensionType;
        }
        
        public List<String> getRelatedWords() {
            return relatedWords;
        }
        
        public void setRelatedWords(List<String> relatedWords) {
            this.relatedWords = relatedWords;
        }
    }
}
