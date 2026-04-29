package com.gameanalysis.service;

import com.gameanalysis.entity.SentimentAnalysis;
import com.gameanalysis.entity.WordCloud;
import com.gameanalysis.mapper.SentimentAnalysisMapper;
import com.gameanalysis.mapper.WordCloudMapper;
import com.gameanalysis.util.TfIdfCalculator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class WordCloudService {
    
    @Autowired
    private SentimentAnalysisMapper sentimentAnalysisMapper;
    
    @Autowired
    private WordCloudMapper wordCloudMapper;
    
    @Autowired
    private TfIdfCalculator tfIdfCalculator;
    
    @Transactional
    public void generateWordCloud(Long gameId) {
        log.info("开始为游戏 {} 生成词云数据", gameId);
        
        List<SentimentAnalysis> analyses = sentimentAnalysisMapper.selectByGameId(gameId);
        
        if (analyses.isEmpty()) {
            log.warn("游戏 {} 没有分析数据", gameId);
            return;
        }
        
        wordCloudMapper.deleteByGameId(gameId);
        
        List<List<String>> allDocuments = new ArrayList<>();
        List<List<String>> positiveDocuments = new ArrayList<>();
        List<List<String>> negativeDocuments = new ArrayList<>();
        
        Map<String, Integer> allWordCount = new HashMap<>();
        Map<String, Integer> positiveWordCount = new HashMap<>();
        Map<String, Integer> negativeWordCount = new HashMap<>();
        
        for (SentimentAnalysis analysis : analyses) {
            List<String> words = analysis.getSegmentedWords();
            if (words == null || words.isEmpty()) {
                continue;
            }
            
            allDocuments.add(words);
            for (String word : words) {
                allWordCount.put(word, allWordCount.getOrDefault(word, 0) + 1);
            }
            
            String sentimentType = analysis.getSentimentType();
            if ("positive".equals(sentimentType)) {
                positiveDocuments.add(words);
                for (String word : words) {
                    positiveWordCount.put(word, positiveWordCount.getOrDefault(word, 0) + 1);
                }
            } else if ("negative".equals(sentimentType)) {
                negativeDocuments.add(words);
                for (String word : words) {
                    negativeWordCount.put(word, negativeWordCount.getOrDefault(word, 0) + 1);
                }
            }
        }
        
        Map<String, Double> allTfIdf = tfIdfCalculator.calculateTfIdf(allDocuments);
        Map<String, Double> positiveTfIdf = tfIdfCalculator.calculateTfIdf(positiveDocuments);
        Map<String, Double> negativeTfIdf = tfIdfCalculator.calculateTfIdf(negativeDocuments);
        
        List<WordCloud> wordClouds = new ArrayList<>();
        
        for (Map.Entry<String, Double> entry : allTfIdf.entrySet()) {
            String word = entry.getKey();
            double tfIdf = entry.getValue();
            int frequency = allWordCount.getOrDefault(word, 0);
            
            if (frequency >= 2) {
                WordCloud wordCloud = new WordCloud();
                wordCloud.setGameId(gameId);
                wordCloud.setWord(word);
                wordCloud.setFrequency(frequency);
                wordCloud.setTfIdf(tfIdf);
                wordCloud.setSentimentType("all");
                wordCloud.setCreateTime(LocalDateTime.now());
                wordClouds.add(wordCloud);
            }
        }
        
        for (Map.Entry<String, Double> entry : positiveTfIdf.entrySet()) {
            String word = entry.getKey();
            double tfIdf = entry.getValue();
            int frequency = positiveWordCount.getOrDefault(word, 0);
            
            if (frequency >= 2) {
                WordCloud wordCloud = new WordCloud();
                wordCloud.setGameId(gameId);
                wordCloud.setWord(word);
                wordCloud.setFrequency(frequency);
                wordCloud.setTfIdf(tfIdf);
                wordCloud.setSentimentType("positive");
                wordCloud.setCreateTime(LocalDateTime.now());
                wordClouds.add(wordCloud);
            }
        }
        
        for (Map.Entry<String, Double> entry : negativeTfIdf.entrySet()) {
            String word = entry.getKey();
            double tfIdf = entry.getValue();
            int frequency = negativeWordCount.getOrDefault(word, 0);
            
            if (frequency >= 2) {
                WordCloud wordCloud = new WordCloud();
                wordCloud.setGameId(gameId);
                wordCloud.setWord(word);
                wordCloud.setFrequency(frequency);
                wordCloud.setTfIdf(tfIdf);
                wordCloud.setSentimentType("negative");
                wordCloud.setCreateTime(LocalDateTime.now());
                wordClouds.add(wordCloud);
            }
        }
        
        if (!wordClouds.isEmpty()) {
            wordCloudMapper.insertBatch(wordClouds);
        }
        
        log.info("游戏 {} 词云数据生成完成，共 {} 条记录", gameId, wordClouds.size());
    }
    
    public List<Map<String, Object>> getWordCloudData(Long gameId, String sentimentType, int limit) {
        List<WordCloud> wordClouds;
        
        if ("all".equals(sentimentType) || sentimentType == null) {
            wordClouds = wordCloudMapper.selectByGameId(gameId, limit);
        } else {
            wordClouds = wordCloudMapper.selectByGameIdAndSentiment(gameId, sentimentType, limit);
        }
        
        List<Map<String, Object>> result = new ArrayList<>();
        for (WordCloud wc : wordClouds) {
            Map<String, Object> item = new HashMap<>();
            item.put("name", wc.getWord());
            item.put("value", wc.getTfIdf() != null ? wc.getTfIdf() * 1000 : wc.getFrequency());
            item.put("frequency", wc.getFrequency());
            item.put("tfIdf", wc.getTfIdf());
            result.add(item);
        }
        
        return result;
    }
    
    public Map<String, List<Map<String, Object>>> getWordCloudComparison(Long gameId, int limit) {
        Map<String, List<Map<String, Object>>> result = new HashMap<>();
        
        result.put("all", getWordCloudData(gameId, "all", limit));
        result.put("positive", getWordCloudData(gameId, "positive", limit));
        result.put("negative", getWordCloudData(gameId, "negative", limit));
        
        return result;
    }
}
