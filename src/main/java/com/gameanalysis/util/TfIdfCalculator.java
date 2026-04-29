package com.gameanalysis.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

@Slf4j
@Component
public class TfIdfCalculator {
    
    public Map<String, Double> calculateTfIdf(List<List<String>> documents) {
        if (documents == null || documents.isEmpty()) {
            return Collections.emptyMap();
        }
        
        Map<String, Integer> docFrequency = new HashMap<>();
        int totalDocs = documents.size();
        
        for (List<String> doc : documents) {
            Set<String> uniqueWords = new HashSet<>(doc);
            for (String word : uniqueWords) {
                docFrequency.put(word, docFrequency.getOrDefault(word, 0) + 1);
            }
        }
        
        Map<String, Double> totalTfIdf = new HashMap<>();
        
        for (List<String> doc : documents) {
            Map<String, Integer> wordCount = new HashMap<>();
            int totalWords = 0;
            
            for (String word : doc) {
                wordCount.put(word, wordCount.getOrDefault(word, 0) + 1);
                totalWords++;
            }
            
            for (Map.Entry<String, Integer> entry : wordCount.entrySet()) {
                String word = entry.getKey();
                int count = entry.getValue();
                
                double tf = (double) count / totalWords;
                double idf = Math.log((double) totalDocs / (docFrequency.get(word) + 1));
                double tfIdf = tf * idf;
                
                totalTfIdf.put(word, totalTfIdf.getOrDefault(word, 0.0) + tfIdf);
            }
        }
        
        return totalTfIdf;
    }
    
    public Map<String, Double> calculateTf(List<String> document) {
        if (document == null || document.isEmpty()) {
            return Collections.emptyMap();
        }
        
        Map<String, Integer> wordCount = new HashMap<>();
        int totalWords = 0;
        
        for (String word : document) {
            wordCount.put(word, wordCount.getOrDefault(word, 0) + 1);
            totalWords++;
        }
        
        Map<String, Double> tfMap = new HashMap<>();
        for (Map.Entry<String, Integer> entry : wordCount.entrySet()) {
            tfMap.put(entry.getKey(), (double) entry.getValue() / totalWords);
        }
        
        return tfMap;
    }
    
    public Map<String, Double> calculateIdf(List<List<String>> documents) {
        if (documents == null || documents.isEmpty()) {
            return Collections.emptyMap();
        }
        
        Map<String, Integer> docFrequency = new HashMap<>();
        int totalDocs = documents.size();
        
        for (List<String> doc : documents) {
            Set<String> uniqueWords = new HashSet<>(doc);
            for (String word : uniqueWords) {
                docFrequency.put(word, docFrequency.getOrDefault(word, 0) + 1);
            }
        }
        
        Map<String, Double> idfMap = new HashMap<>();
        for (Map.Entry<String, Integer> entry : docFrequency.entrySet()) {
            double idf = Math.log((double) totalDocs / (entry.getValue() + 1));
            idfMap.put(entry.getKey(), idf);
        }
        
        return idfMap;
    }
    
    public List<Map.Entry<String, Double>> getTopWords(Map<String, Double> tfIdfMap, int topN) {
        if (tfIdfMap == null || tfIdfMap.isEmpty()) {
            return Collections.emptyList();
        }
        
        List<Map.Entry<String, Double>> list = new ArrayList<>(tfIdfMap.entrySet());
        list.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        
        return list.subList(0, Math.min(topN, list.size()));
    }
}
