package com.gameanalysis.controller;

import com.gameanalysis.entity.Result;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/")
public class PageController {
    
    @GetMapping
    public String index() {
        return "index";
    }
    
    @GetMapping("/game/{gameId}")
    public String gameDetail(@PathVariable Long gameId) {
        return "game-detail";
    }
    
    @GetMapping("/analysis/{gameId}")
    public String analysis(@PathVariable Long gameId) {
        return "analysis";
    }
    
    @GetMapping("/dashboard")
    public String dashboard() {
        return "dashboard";
    }
}
