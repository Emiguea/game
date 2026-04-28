package com.gameanalysis.util;

import com.hankcs.hanlp.HanLP;
import com.hankcs.hanlp.seg.common.Term;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Pattern;

@Slf4j
@Component
public class HanLPUtil {
    
    private static final Set<String> STOP_WORDS = new HashSet<>();
    
    private static final Pattern NUMBER_PATTERN = Pattern.compile("^\\d+(\\.\\d+)?$");
    private static final Pattern ENGLISH_PATTERN = Pattern.compile("^[a-zA-Z]+$");
    private static final Pattern SYMBOL_PATTERN = Pattern.compile("^[\\pP\\pS]+$");
    
    @PostConstruct
    public void init() {
        loadStopWords();
        configureHanLP();
    }
    
    private void loadStopWords() {
        try (InputStream is = getClass().getResourceAsStream("/stopwords.txt");
             BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty()) {
                    STOP_WORDS.add(line);
                }
            }
            log.info("加载停用词表，共 {} 个停用词", STOP_WORDS.size());
        } catch (IOException e) {
            log.warn("加载停用词表失败: {}", e.getMessage());
        }
    }
    
    private void configureHanLP() {
        HanLP.Config.enableDebug = false;
        HanLP.Config.ShowTermNature = false;
        HanLP.Config.Normalization = true;
    }
    
    public static List<String> segment(String text) {
        if (text == null || text.trim().isEmpty()) {
            return Collections.emptyList();
        }
        
        List<Term> terms = HanLP.segment(text);
        List<String> words = new ArrayList<>();
        
        for (Term term : terms) {
            String word = term.word.trim();
            if (isValidWord(word)) {
                words.add(word);
            }
        }
        
        return words;
    }
    
    public static List<String> segmentWithFilter(String text) {
        if (text == null || text.trim().isEmpty()) {
            return Collections.emptyList();
        }
        
        List<Term> terms = HanLP.segment(text);
        List<String> words = new ArrayList<>();
        
        for (Term term : terms) {
            String word = term.word.trim();
            if (isValidWord(word) && !isStopWord(word)) {
                words.add(word);
            }
        }
        
        return words;
    }
    
    public static List<String> extractKeywords(String text, int count) {
        if (text == null || text.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return HanLP.extractKeyword(text, count);
    }
    
    public static List<String> extractKeywords(List<String> words, int count) {
        if (words == null || words.isEmpty()) {
            return Collections.emptyList();
        }
        
        Map<String, Integer> frequencyMap = new HashMap<>();
        for (String word : words) {
            if (isValidWord(word) && !isStopWord(word)) {
                frequencyMap.put(word, frequencyMap.getOrDefault(word, 0) + 1);
            }
        }
        
        List<Map.Entry<String, Integer>> list = new ArrayList<>(frequencyMap.entrySet());
        list.sort((a, b) -> b.getValue().compareTo(a.getValue()));
        
        List<String> keywords = new ArrayList<>();
        for (int i = 0; i < Math.min(count, list.size()); i++) {
            keywords.add(list.get(i).getKey());
        }
        
        return keywords;
    }
    
    private static boolean isValidWord(String word) {
        if (word == null || word.length() < 2) {
            return false;
        }
        
        if (NUMBER_PATTERN.matcher(word).matches()) {
            return false;
        }
        
        if (SYMBOL_PATTERN.matcher(word).matches()) {
            return false;
        }
        
        return true;
    }
    
    private static boolean isStopWord(String word) {
        return STOP_WORDS.contains(word);
    }
    
    public static String extractSummary(String text, int length) {
        if (text == null || text.trim().isEmpty()) {
            return "";
        }
        return HanLP.extractSummary(text, length);
    }
}
