package com.gameanalysis.controller;

import com.gameanalysis.entity.AssociationRule;
import com.gameanalysis.entity.DimensionScore;
import com.gameanalysis.entity.NegativeReviewCluster;
import com.gameanalysis.entity.Result;
import com.gameanalysis.entity.VersionComparison;
import com.gameanalysis.service.AssociationRuleService;
import com.gameanalysis.service.DimensionAnalysisService;
import com.gameanalysis.service.NegativeReviewClusterService;
import com.gameanalysis.service.VersionComparisonService;
import com.gameanalysis.service.WordCloudService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/analysis")
public class AnalysisController {
    
    @Autowired
    private WordCloudService wordCloudService;
    
    @Autowired
    private AssociationRuleService associationRuleService;
    
    @Autowired
    private DimensionAnalysisService dimensionAnalysisService;
    
    @Autowired
    private VersionComparisonService versionComparisonService;
    
    @Autowired
    private NegativeReviewClusterService negativeReviewClusterService;
    
    @PostMapping("/word-cloud/{gameId}")
    public Result<String> generateWordCloud(@PathVariable Long gameId) {
        wordCloudService.generateWordCloud(gameId);
        return Result.success("词云数据生成完成");
    }
    
    @GetMapping("/word-cloud/{gameId}")
    public Result<List<Map<String, Object>>> getWordCloud(
            @PathVariable Long gameId,
            @RequestParam(defaultValue = "all") String sentimentType,
            @RequestParam(defaultValue = "100") int limit) {
        List<Map<String, Object>> wordCloud = wordCloudService.getWordCloudData(gameId, sentimentType, limit);
        return Result.success(wordCloud);
    }
    
    @GetMapping("/word-cloud/{gameId}/comparison")
    public Result<Map<String, List<Map<String, Object>>>> getWordCloudComparison(
            @PathVariable Long gameId,
            @RequestParam(defaultValue = "50") int limit) {
        Map<String, List<Map<String, Object>>> comparison = wordCloudService.getWordCloudComparison(gameId, limit);
        return Result.success(comparison);
    }
    
    @PostMapping("/association-rules/{gameId}")
    public Result<String> generateAssociationRules(
            @PathVariable Long gameId,
            @RequestParam(defaultValue = "0.05") double minSupport,
            @RequestParam(defaultValue = "0.3") double minConfidence) {
        associationRuleService.generateAssociationRules(gameId, minSupport, minConfidence);
        return Result.success("关联规则生成完成");
    }
    
    @GetMapping("/association-rules/{gameId}")
    public Result<List<AssociationRule>> getAssociationRules(
            @PathVariable Long gameId,
            @RequestParam(defaultValue = "50") int limit) {
        List<AssociationRule> rules = associationRuleService.getAssociationRules(gameId, limit);
        return Result.success(rules);
    }
    
    @GetMapping("/association-rules/{gameId}/chart")
    public Result<List<Map<String, Object>>> getAssociationRulesForChart(
            @PathVariable Long gameId,
            @RequestParam(defaultValue = "50") int limit) {
        List<Map<String, Object>> chartData = associationRuleService.getAssociationRulesForChart(gameId, limit);
        return Result.success(chartData);
    }
    
    @PostMapping("/dimensions/{gameId}")
    public Result<String> analyzeDimensions(@PathVariable Long gameId) {
        dimensionAnalysisService.analyzeDimensions(gameId);
        return Result.success("多维度评分分析完成");
    }
    
    @GetMapping("/dimensions/{gameId}")
    public Result<List<DimensionScore>> getDimensionScores(@PathVariable Long gameId) {
        List<DimensionScore> scores = dimensionAnalysisService.getDimensionScores(gameId);
        return Result.success(scores);
    }
    
    @GetMapping("/dimensions/{gameId}/chart")
    public Result<Map<String, Object>> getDimensionScoresForChart(@PathVariable Long gameId) {
        Map<String, Object> chartData = dimensionAnalysisService.getDimensionScoresForChart(gameId);
        return Result.success(chartData);
    }
    
    @PostMapping("/version-comparison/{gameId}")
    public Result<String> analyzeVersionComparison(@PathVariable Long gameId) {
        versionComparisonService.analyzeVersionComparison(gameId);
        return Result.success("版本对比分析完成");
    }
    
    @GetMapping("/version-comparison/{gameId}")
    public Result<List<VersionComparison>> getVersionComparisons(@PathVariable Long gameId) {
        List<VersionComparison> comparisons = versionComparisonService.getVersionComparisons(gameId);
        return Result.success(comparisons);
    }
    
    @GetMapping("/version-comparison/{gameId}/chart")
    public Result<Map<String, Object>> getVersionComparisonForChart(@PathVariable Long gameId) {
        Map<String, Object> chartData = versionComparisonService.getVersionComparisonForChart(gameId);
        return Result.success(chartData);
    }
    
    @GetMapping("/version-comparison/{gameId}/compare")
    public Result<Map<String, Object>> compareTwoVersions(
            @PathVariable Long gameId,
            @RequestParam String version1,
            @RequestParam String version2) {
        Map<String, Object> comparison = versionComparisonService.compareTwoVersions(gameId, version1, version2);
        if (comparison == null) {
            return Result.error("版本数据不存在");
        }
        return Result.success(comparison);
    }
    
    @PostMapping("/negative-clusters/{gameId}")
    public Result<String> clusterNegativeReviews(
            @PathVariable Long gameId,
            @RequestParam(defaultValue = "5") int clusterCount) {
        negativeReviewClusterService.clusterNegativeReviews(gameId, clusterCount);
        return Result.success("差评聚类分析完成");
    }
    
    @GetMapping("/negative-clusters/{gameId}")
    public Result<List<NegativeReviewCluster>> getNegativeClusters(@PathVariable Long gameId) {
        List<NegativeReviewCluster> clusters = negativeReviewClusterService.getNegativeClusters(gameId);
        return Result.success(clusters);
    }
    
    @GetMapping("/negative-clusters/{gameId}/chart")
    public Result<Map<String, Object>> getNegativeClustersForChart(@PathVariable Long gameId) {
        Map<String, Object> chartData = negativeReviewClusterService.getNegativeClustersForChart(gameId);
        return Result.success(chartData);
    }
    
    @PostMapping("/all/{gameId}")
    public Result<String> runAllAnalysis(@PathVariable Long gameId) {
        wordCloudService.generateWordCloud(gameId);
        associationRuleService.generateAssociationRules(gameId);
        dimensionAnalysisService.analyzeDimensions(gameId);
        versionComparisonService.analyzeVersionComparison(gameId);
        negativeReviewClusterService.clusterNegativeReviews(gameId);
        return Result.success("所有分析任务已启动");
    }
}
