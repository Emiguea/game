package com.gameanalysis.service;

import com.gameanalysis.entity.AssociationRule;
import com.gameanalysis.entity.SentimentAnalysis;
import com.gameanalysis.mapper.AssociationRuleMapper;
import com.gameanalysis.mapper.SentimentAnalysisMapper;
import com.gameanalysis.util.AprioriAlgorithm;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
public class AssociationRuleService {
    
    @Autowired
    private SentimentAnalysisMapper sentimentAnalysisMapper;
    
    @Autowired
    private AssociationRuleMapper associationRuleMapper;
    
    @Autowired
    private AprioriAlgorithm aprioriAlgorithm;
    
    private static final double DEFAULT_MIN_SUPPORT = 0.05;
    private static final double DEFAULT_MIN_CONFIDENCE = 0.3;
    
    @Transactional
    public void generateAssociationRules(Long gameId) {
        generateAssociationRules(gameId, DEFAULT_MIN_SUPPORT, DEFAULT_MIN_CONFIDENCE);
    }
    
    @Transactional
    public void generateAssociationRules(Long gameId, double minSupport, double minConfidence) {
        log.info("开始为游戏 {} 生成关联规则，支持度: {}, 置信度: {}", gameId, minSupport, minConfidence);
        
        List<SentimentAnalysis> analyses = sentimentAnalysisMapper.selectByGameId(gameId);
        
        if (analyses.isEmpty()) {
            log.warn("游戏 {} 没有分析数据", gameId);
            return;
        }
        
        associationRuleMapper.deleteByGameId(gameId);
        
        List<Set<String>> transactions = new ArrayList<>();
        
        for (SentimentAnalysis analysis : analyses) {
            List<String> keywords = analysis.getKeywords();
            if (keywords != null && !keywords.isEmpty()) {
                transactions.add(new HashSet<>(keywords));
            }
        }
        
        if (transactions.size() < 10) {
            log.warn("游戏 {} 有效事务数量不足，无法生成关联规则", gameId);
            return;
        }
        
        List<AprioriAlgorithm.AssociationRule> rules = aprioriAlgorithm.runApriori(
                transactions, minSupport, minConfidence);
        
        if (rules.isEmpty()) {
            log.info("游戏 {} 没有生成有效关联规则", gameId);
            return;
        }
        
        List<AssociationRule> associationRules = new ArrayList<>();
        
        for (AprioriAlgorithm.AssociationRule rule : rules) {
            AssociationRule ar = new AssociationRule();
            ar.setGameId(gameId);
            ar.setAntecedent(rule.getAntecedent());
            ar.setConsequent(rule.getConsequent());
            ar.setSupport(rule.getSupport());
            ar.setConfidence(rule.getConfidence());
            ar.setLift(rule.getLift());
            ar.setCreateTime(LocalDateTime.now());
            associationRules.add(ar);
        }
        
        if (!associationRules.isEmpty()) {
            associationRuleMapper.insertBatch(associationRules);
        }
        
        log.info("游戏 {} 关联规则生成完成，共 {} 条规则", gameId, associationRules.size());
    }
    
    public List<Map<String, Object>> getAssociationRulesForChart(Long gameId, int limit) {
        List<AssociationRule> rules = associationRuleMapper.selectByGameId(gameId, limit);
        
        List<Map<String, Object>> result = new ArrayList<>();
        Set<String> allNodes = new HashSet<>();
        
        for (AssociationRule rule : rules) {
            List<String> antecedent = rule.getAntecedent();
            List<String> consequent = rule.getConsequent();
            
            if (antecedent != null) {
                allNodes.addAll(antecedent);
            }
            if (consequent != null) {
                allNodes.addAll(consequent);
            }
        }
        
        List<Map<String, Object>> nodes = new ArrayList<>();
        Map<String, Integer> nodeIndex = new HashMap<>();
        int index = 0;
        
        for (String node : allNodes) {
            Map<String, Object> nodeMap = new HashMap<>();
            nodeMap.put("name", node);
            nodeMap.put("symbolSize", 30);
            nodes.add(nodeMap);
            nodeIndex.put(node, index++);
        }
        
        List<Map<String, Object>> links = new ArrayList<>();
        
        for (AssociationRule rule : rules) {
            List<String> antecedent = rule.getAntecedent();
            List<String> consequent = rule.getConsequent();
            
            if (antecedent == null || consequent == null) {
                continue;
            }
            
            for (String a : antecedent) {
                for (String c : consequent) {
                    Map<String, Object> linkMap = new HashMap<>();
                    linkMap.put("source", a);
                    linkMap.put("target", c);
                    linkMap.put("support", rule.getSupport());
                    linkMap.put("confidence", rule.getConfidence());
                    linkMap.put("lift", rule.getLift());
                    linkMap.put("value", rule.getConfidence());
                    links.add(linkMap);
                }
            }
        }
        
        Map<String, Object> chartData = new HashMap<>();
        chartData.put("nodes", nodes);
        chartData.put("links", links);
        result.add(chartData);
        
        return result;
    }
    
    public List<AssociationRule> getAssociationRules(Long gameId, int limit) {
        return associationRuleMapper.selectByGameId(gameId, limit);
    }
    
    public List<AssociationRule> getAssociationRulesByConfidence(Long gameId, double minConfidence, int limit) {
        return associationRuleMapper.selectByGameIdAndMinConfidence(gameId, minConfidence, limit);
    }
}
