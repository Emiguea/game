package com.gameanalysis.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Slf4j
@Component
public class SentimentDictionary {
    
    private static final Set<String> POSITIVE_WORDS = new HashSet<>();
    private static final Set<String> NEGATIVE_WORDS = new HashSet<>();
    private static final Set<String> DEGREE_WORDS = new HashSet<>();
    private static final Set<String> NEGATION_WORDS = new HashSet<>();
    
    private static final Map<String, Double> DEGREE_MAP = new HashMap<>();
    
    @PostConstruct
    public void init() {
        loadPositiveWords();
        loadNegativeWords();
        loadDegreeWords();
        loadNegationWords();
    }
    
    private void loadPositiveWords() {
        loadWords("/dict/positive.txt", POSITIVE_WORDS);
        log.info("加载正面情感词，共 {} 个", POSITIVE_WORDS.size());
    }
    
    private void loadNegativeWords() {
        loadWords("/dict/negative.txt", NEGATIVE_WORDS);
        log.info("加载负面情感词，共 {} 个", NEGATIVE_WORDS.size());
    }
    
    private void loadDegreeWords() {
        try (InputStream is = getClass().getResourceAsStream("/dict/degree.txt");
             BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty()) {
                    String[] parts = line.split("\t");
                    if (parts.length >= 2) {
                        String word = parts[0].trim();
                        double degree = Double.parseDouble(parts[1].trim());
                        DEGREE_WORDS.add(word);
                        DEGREE_MAP.put(word, degree);
                    }
                }
            }
            log.info("加载程度副词，共 {} 个", DEGREE_WORDS.size());
        } catch (IOException e) {
            log.warn("加载程度副词表失败: {}", e.getMessage());
        }
    }
    
    private void loadNegationWords() {
        loadWords("/dict/negation.txt", NEGATION_WORDS);
        log.info("加载否定词，共 {} 个", NEGATION_WORDS.size());
    }
    
    private void loadWords(String path, Set<String> set) {
        try (InputStream is = getClass().getResourceAsStream(path);
             BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty()) {
                    set.add(line);
                }
            }
        } catch (IOException e) {
            log.warn("加载词典失败 {}: {}", path, e.getMessage());
        }
    }
    
    public SentimentResult analyzeSentiment(List<String> words) {
        if (words == null || words.isEmpty()) {
            return new SentimentResult("neutral", 0.5, 0.0, 0.0);
        }
        
        double positiveScore = 0.0;
        double negativeScore = 0.0;
        int negationCount = 0;
        double degreeMultiplier = 1.0;
        
        for (int i = 0; i < words.size(); i++) {
            String word = words.get(i);
            
            if (isNegation(word)) {
                negationCount++;
                continue;
            }
            
            if (isDegree(word)) {
                degreeMultiplier = getDegree(word);
                continue;
            }
            
            double wordScore = 0.0;
            
            if (isPositive(word)) {
                wordScore = 1.0 * degreeMultiplier;
                if (negationCount % 2 == 1) {
                    wordScore = -wordScore;
                }
            } else if (isNegative(word)) {
                wordScore = -1.0 * degreeMultiplier;
                if (negationCount % 2 == 1) {
                    wordScore = -wordScore;
                }
            }
            
            if (wordScore > 0) {
                positiveScore += wordScore;
            } else if (wordScore < 0) {
                negativeScore += Math.abs(wordScore);
            }
            
            negationCount = 0;
            degreeMultiplier = 1.0;
        }
        
        double totalScore = positiveScore + negativeScore;
        double sentimentScore;
        String sentimentType;
        
        if (totalScore == 0) {
            sentimentScore = 0.5;
            sentimentType = "neutral";
        } else {
            sentimentScore = positiveScore / totalScore;
            
            if (sentimentScore > 0.6) {
                sentimentType = "positive";
            } else if (sentimentScore < 0.4) {
                sentimentType = "negative";
            } else {
                sentimentType = "neutral";
            }
        }
        
        return new SentimentResult(sentimentType, sentimentScore, positiveScore, negativeScore);
    }
    
    public boolean isPositive(String word) {
        return POSITIVE_WORDS.contains(word);
    }
    
    public boolean isNegative(String word) {
        return NEGATIVE_WORDS.contains(word);
    }
    
    public boolean isNegation(String word) {
        return NEGATION_WORDS.contains(word);
    }
    
    public boolean isDegree(String word) {
        return DEGREE_WORDS.contains(word);
    }
    
    public double getDegree(String word) {
        return DEGREE_MAP.getOrDefault(word, 1.0);
    }
    
    public static class SentimentResult {
        private String sentimentType;
        private double sentimentScore;
        private double positiveScore;
        private double negativeScore;
        
        public SentimentResult(String sentimentType, double sentimentScore, double positiveScore, double negativeScore) {
            this.sentimentType = sentimentType;
            this.sentimentScore = sentimentScore;
            this.positiveScore = positiveScore;
            this.negativeScore = negativeScore;
        }
        
        public String getSentimentType() {
            return sentimentType;
        }
        
        public double getSentimentScore() {
            return sentimentScore;
        }
        
        public double getPositiveScore() {
            return positiveScore;
        }
        
        public double getNegativeScore() {
            return negativeScore;
        }
    }
}
