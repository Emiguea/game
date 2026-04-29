package com.gameanalysis.service;

import com.gameanalysis.entity.NegativeReviewCluster;
import com.gameanalysis.entity.Review;
import com.gameanalysis.entity.SentimentAnalysis;
import com.gameanalysis.mapper.NegativeReviewClusterMapper;
import com.gameanalysis.mapper.ReviewMapper;
import com.gameanalysis.mapper.SentimentAnalysisMapper;
import com.gameanalysis.util.HanLPUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class NegativeReviewClusterService {
    
    @Autowired
    private ReviewMapper reviewMapper;
    
    @Autowired
    private SentimentAnalysisMapper sentimentAnalysisMapper;
    
    @Autowired
    private NegativeReviewClusterMapper negativeReviewClusterMapper;
    
    private static final int DEFAULT_CLUSTER_COUNT = 5;
    private static final int KEYWORD_COUNT = 10;
    private static final int EXAMPLE_COUNT = 3;
    
    @Transactional
    public void clusterNegativeReviews(Long gameId) {
        clusterNegativeReviews(gameId, DEFAULT_CLUSTER_COUNT);
    }
    
    @Transactional
    public void clusterNegativeReviews(Long gameId, int clusterCount) {
        log.info("开始对游戏 {} 的差评进行聚类分析", gameId);
        
        List<SentimentAnalysis> negativeAnalyses = sentimentAnalysisMapper.selectByGameIdAndSentiment(
                gameId, "negative", 10000);
        
        if (negativeAnalyses.isEmpty()) {
            log.warn("游戏 {} 没有差评数据", gameId);
            return;
        }
        
        negativeReviewClusterMapper.deleteByGameId(gameId);
        
        List<NegativeReviewDocument> documents = new ArrayList<>();
        
        for (SentimentAnalysis analysis : negativeAnalyses) {
            List<String> keywords = analysis.getKeywords();
            if (keywords != null && !keywords.isEmpty()) {
                NegativeReviewDocument doc = new NegativeReviewDocument();
                doc.setReviewId(analysis.getReviewId());
                doc.setKeywords(keywords);
                documents.add(doc);
            }
        }
        
        if (documents.size() < clusterCount) {
            log.warn("游戏 {} 差评数量不足，无法进行聚类", gameId);
            return;
        }
        
        List<Cluster> clusters = performKMeans(documents, clusterCount);
        
        List<NegativeReviewCluster> clusterResults = new ArrayList<>();
        
        int clusterId = 0;
        for (Cluster cluster : clusters) {
            if (cluster.getDocuments().isEmpty()) {
                continue;
            }
            
            NegativeReviewCluster result = new NegativeReviewCluster();
            result.setGameId(gameId);
            result.setClusterId(clusterId++);
            result.setReviewCount(cluster.getDocuments().size());
            
            Map<String, Integer> keywordFrequency = new HashMap<>();
            List<String> exampleContents = new ArrayList<>();
            
            for (NegativeReviewDocument doc : cluster.getDocuments()) {
                for (String keyword : doc.getKeywords()) {
                    keywordFrequency.put(keyword, keywordFrequency.getOrDefault(keyword, 0) + 1);
                }
                
                if (exampleContents.size() < EXAMPLE_COUNT) {
                    Review review = reviewMapper.selectById(doc.getReviewId());
                    if (review != null && review.getContent() != null) {
                        String content = review.getContent();
                        if (content.length() > 200) {
                            content = content.substring(0, 200) + "...";
                        }
                        exampleContents.add(content);
                    }
                }
            }
            
            List<String> topKeywords = keywordFrequency.entrySet().stream()
                    .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                    .limit(KEYWORD_COUNT)
                    .map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            
            String clusterName = generateClusterName(topKeywords);
            result.setClusterName(clusterName);
            result.setTopKeywords(topKeywords);
            result.setExampleReviews(exampleContents);
            result.setCreateTime(LocalDateTime.now());
            
            clusterResults.add(result);
        }
        
        if (!clusterResults.isEmpty()) {
            negativeReviewClusterMapper.insertBatch(clusterResults);
        }
        
        log.info("游戏 {} 差评聚类分析完成，共 {} 个聚类", gameId, clusterResults.size());
    }
    
    private List<Cluster> performKMeans(List<NegativeReviewDocument> documents, int k) {
        if (documents.isEmpty() || k <= 0) {
            return Collections.emptyList();
        }
        
        List<Map<String, Double>> centroids = initializeCentroids(documents, k);
        List<Integer> assignments = new ArrayList<>(Collections.nCopies(documents.size(), -1));
        
        int maxIterations = 20;
        for (int iteration = 0; iteration < maxIterations; iteration++) {
            boolean changed = false;
            
            for (int i = 0; i < documents.size(); i++) {
                NegativeReviewDocument doc = documents.get(i);
                int closestCentroid = findClosestCentroid(doc, centroids);
                
                if (assignments.get(i) != closestCentroid) {
                    assignments.set(i, closestCentroid);
                    changed = true;
                }
            }
            
            if (!changed) {
                break;
            }
            
            centroids = updateCentroids(documents, assignments, k);
        }
        
        List<Cluster> clusters = new ArrayList<>();
        for (int i = 0; i < k; i++) {
            Cluster cluster = new Cluster();
            for (int j = 0; j < documents.size(); j++) {
                if (assignments.get(j) == i) {
                    cluster.getDocuments().add(documents.get(j));
                }
            }
            clusters.add(cluster);
        }
        
        return clusters;
    }
    
    private List<Map<String, Double>> initializeCentroids(List<NegativeReviewDocument> documents, int k) {
        List<Map<String, Double>> centroids = new ArrayList<>();
        Random random = new Random();
        
        Set<Integer> selectedIndices = new HashSet<>();
        while (selectedIndices.size() < k && selectedIndices.size() < documents.size()) {
            int index = random.nextInt(documents.size());
            if (selectedIndices.add(index)) {
                Map<String, Double> centroid = new HashMap<>();
                for (String keyword : documents.get(index).getKeywords()) {
                    centroid.put(keyword, 1.0);
                }
                centroids.add(centroid);
            }
        }
        
        return centroids;
    }
    
    private int findClosestCentroid(NegativeReviewDocument doc, List<Map<String, Double>> centroids) {
        double maxSimilarity = -1;
        int closestIndex = 0;
        
        for (int i = 0; i < centroids.size(); i++) {
            double similarity = calculateCosineSimilarity(doc.getKeywords(), centroids.get(i));
            if (similarity > maxSimilarity) {
                maxSimilarity = similarity;
                closestIndex = i;
            }
        }
        
        return closestIndex;
    }
    
    private double calculateCosineSimilarity(List<String> keywords, Map<String, Double> centroid) {
        Set<String> allWords = new HashSet<>(keywords);
        allWords.addAll(centroid.keySet());
        
        double dotProduct = 0;
        double docNorm = 0;
        double centroidNorm = 0;
        
        for (String word : allWords) {
            double docVal = keywords.contains(word) ? 1.0 : 0.0;
            double centroidVal = centroid.getOrDefault(word, 0.0);
            
            dotProduct += docVal * centroidVal;
            docNorm += docVal * docVal;
            centroidNorm += centroidVal * centroidVal;
        }
        
        if (docNorm == 0 || centroidNorm == 0) {
            return 0;
        }
        
        return dotProduct / (Math.sqrt(docNorm) * Math.sqrt(centroidNorm));
    }
    
    private List<Map<String, Double>> updateCentroids(List<NegativeReviewDocument> documents, 
                                                        List<Integer> assignments, int k) {
        List<Map<String, Double>> newCentroids = new ArrayList<>();
        
        for (int i = 0; i < k; i++) {
            Map<String, Double> centroid = new HashMap<>();
            int count = 0;
            
            for (int j = 0; j < documents.size(); j++) {
                if (assignments.get(j) == i) {
                    count++;
                    for (String keyword : documents.get(j).getKeywords()) {
                        centroid.put(keyword, centroid.getOrDefault(keyword, 0.0) + 1.0);
                    }
                }
            }
            
            if (count > 0) {
                for (Map.Entry<String, Double> entry : centroid.entrySet()) {
                    entry.setValue(entry.getValue() / count);
                }
            }
            
            newCentroids.add(centroid);
        }
        
        return newCentroids;
    }
    
    private String generateClusterName(List<String> topKeywords) {
        if (topKeywords.isEmpty()) {
            return "其他问题";
        }
        
        StringBuilder name = new StringBuilder();
        int count = Math.min(3, topKeywords.size());
        for (int i = 0; i < count; i++) {
            if (i > 0) {
                name.append("/");
            }
            name.append(topKeywords.get(i));
        }
        
        return name.toString();
    }
    
    public List<NegativeReviewCluster> getNegativeClusters(Long gameId) {
        return negativeReviewClusterMapper.selectByGameId(gameId);
    }
    
    public Map<String, Object> getNegativeClustersForChart(Long gameId) {
        List<NegativeReviewCluster> clusters = negativeReviewClusterMapper.selectByGameId(gameId);
        
        Map<String, Object> result = new HashMap<>();
        List<String> clusterNames = new ArrayList<>();
        List<Integer> reviewCounts = new ArrayList<>();
        List<List<String>> keywords = new ArrayList<>();
        
        for (NegativeReviewCluster cluster : clusters) {
            clusterNames.add(cluster.getClusterName());
            reviewCounts.add(cluster.getReviewCount());
            keywords.add(cluster.getTopKeywords());
        }
        
        result.put("clusterNames", clusterNames);
        result.put("reviewCounts", reviewCounts);
        result.put("keywords", keywords);
        
        return result;
    }
    
    private static class NegativeReviewDocument {
        private Long reviewId;
        private List<String> keywords;
        
        public Long getReviewId() {
            return reviewId;
        }
        
        public void setReviewId(Long reviewId) {
            this.reviewId = reviewId;
        }
        
        public List<String> getKeywords() {
            return keywords;
        }
        
        public void setKeywords(List<String> keywords) {
            this.keywords = keywords;
        }
    }
    
    private static class Cluster {
        private List<NegativeReviewDocument> documents = new ArrayList<>();
        
        public List<NegativeReviewDocument> getDocuments() {
            return documents;
        }
    }
}
