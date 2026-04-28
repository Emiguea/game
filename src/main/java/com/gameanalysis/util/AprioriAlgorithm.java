package com.gameanalysis.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

@Slf4j
@Component
public class AprioriAlgorithm {
    
    public List<AssociationRule> runApriori(List<Set<String>> transactions, 
                                               double minSupport, double minConfidence) {
        if (transactions == null || transactions.isEmpty()) {
            return Collections.emptyList();
        }
        
        Map<Set<String>, Integer> itemSets = findFrequentItemSets(transactions, minSupport);
        
        List<AssociationRule> rules = generateRules(itemSets, minConfidence);
        
        log.info("Apriori算法完成，生成 {} 条关联规则", rules.size());
        return rules;
    }
    
    private Map<Set<String>, Integer> findFrequentItemSets(List<Set<String>> transactions, 
                                                              double minSupport) {
        Map<Set<String>, Integer> frequentItemSets = new HashMap<>();
        int totalTransactions = transactions.size();
        
        Map<String, Integer> oneItemSets = getOneItemSets(transactions);
        
        for (Map.Entry<String, Integer> entry : oneItemSets.entrySet()) {
            double support = (double) entry.getValue() / totalTransactions;
            if (support >= minSupport) {
                Set<String> itemSet = new HashSet<>();
                itemSet.add(entry.getKey());
                frequentItemSets.put(itemSet, entry.getValue());
            }
        }
        
        Map<Set<String>, Integer> currentItemSets = new HashMap<>(frequentItemSets);
        int k = 2;
        
        while (!currentItemSets.isEmpty()) {
            Set<Set<String>> candidateItemSets = generateCandidates(currentItemSets.keySet(), k);
            
            Map<Set<String>, Integer> candidateCounts = new HashMap<>();
            for (Set<String> transaction : transactions) {
                for (Set<String> candidate : candidateItemSets) {
                    if (transaction.containsAll(candidate)) {
                        candidateCounts.put(candidate, candidateCounts.getOrDefault(candidate, 0) + 1);
                    }
                }
            }
            
            currentItemSets = new HashMap<>();
            for (Map.Entry<Set<String>, Integer> entry : candidateCounts.entrySet()) {
                double support = (double) entry.getValue() / totalTransactions;
                if (support >= minSupport) {
                    currentItemSets.put(entry.getKey(), entry.getValue());
                    frequentItemSets.put(entry.getKey(), entry.getValue());
                }
            }
            
            k++;
        }
        
        return frequentItemSets;
    }
    
    private Map<String, Integer> getOneItemSets(List<Set<String>> transactions) {
        Map<String, Integer> itemCounts = new HashMap<>();
        for (Set<String> transaction : transactions) {
            for (String item : transaction) {
                itemCounts.put(item, itemCounts.getOrDefault(item, 0) + 1);
            }
        }
        return itemCounts;
    }
    
    private Set<Set<String>> generateCandidates(Set<Set<String>> itemSets, int k) {
        Set<Set<String>> candidates = new HashSet<>();
        List<Set<String>> itemSetList = new ArrayList<>(itemSets);
        
        for (int i = 0; i < itemSetList.size(); i++) {
            for (int j = i + 1; j < itemSetList.size(); j++) {
                Set<String> set1 = itemSetList.get(i);
                Set<String> set2 = itemSetList.get(j);
                
                Set<String> union = new HashSet<>(set1);
                union.addAll(set2);
                
                if (union.size() == k) {
                    candidates.add(union);
                }
            }
        }
        
        return candidates;
    }
    
    private List<AssociationRule> generateRules(Map<Set<String>, Integer> itemSets, 
                                                  double minConfidence) {
        List<AssociationRule> rules = new ArrayList<>();
        
        for (Map.Entry<Set<String>, Integer> entry : itemSets.entrySet()) {
            Set<String> itemSet = entry.getKey();
            int itemSetCount = entry.getValue();
            
            if (itemSet.size() >= 2) {
                List<Set<String>> subsets = generateSubsets(itemSet);
                
                for (Set<String> antecedent : subsets) {
                    if (antecedent.isEmpty() || antecedent.size() == itemSet.size()) {
                        continue;
                    }
                    
                    Set<String> consequent = new HashSet<>(itemSet);
                    consequent.removeAll(antecedent);
                    
                    int antecedentCount = itemSets.getOrDefault(antecedent, 0);
                    
                    if (antecedentCount > 0) {
                        double confidence = (double) itemSetCount / antecedentCount;
                        
                        if (confidence >= minConfidence) {
                            int totalTransactions = 0;
                            for (Integer count : itemSets.values()) {
                                totalTransactions = Math.max(totalTransactions, count);
                            }
                            
                            double support = (double) itemSetCount / totalTransactions;
                            
                            int consequentCount = itemSets.getOrDefault(consequent, 0);
                            double lift = (double) itemSetCount * totalTransactions / 
                                         (antecedentCount * (double) consequentCount);
                            
                            AssociationRule rule = new AssociationRule(
                                    new ArrayList<>(antecedent),
                                    new ArrayList<>(consequent),
                                    support,
                                    confidence,
                                    lift
                            );
                            rules.add(rule);
                        }
                    }
                }
            }
        }
        
        return rules;
    }
    
    private List<Set<String>> generateSubsets(Set<String> itemSet) {
        List<Set<String>> subsets = new ArrayList<>();
        List<String> items = new ArrayList<>(itemSet);
        
        int n = items.size();
        for (int i = 0; i < (1 << n); i++) {
            Set<String> subset = new HashSet<>();
            for (int j = 0; j < n; j++) {
                if ((i & (1 << j)) != 0) {
                    subset.add(items.get(j));
                }
            }
            subsets.add(subset);
        }
        
        return subsets;
    }
    
    public static class AssociationRule {
        private List<String> antecedent;
        private List<String> consequent;
        private double support;
        private double confidence;
        private double lift;
        
        public AssociationRule(List<String> antecedent, List<String> consequent, 
                                double support, double confidence, double lift) {
            this.antecedent = antecedent;
            this.consequent = consequent;
            this.support = support;
            this.confidence = confidence;
            this.lift = lift;
        }
        
        public List<String> getAntecedent() {
            return antecedent;
        }
        
        public List<String> getConsequent() {
            return consequent;
        }
        
        public double getSupport() {
            return support;
        }
        
        public double getConfidence() {
            return confidence;
        }
        
        public double getLift() {
            return lift;
        }
    }
}
