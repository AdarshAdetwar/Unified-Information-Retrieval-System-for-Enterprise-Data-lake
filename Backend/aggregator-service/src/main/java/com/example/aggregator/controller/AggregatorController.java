package com.example.aggregator.controller;

import com.example.aggregator.service.AggregatorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class AggregatorController {

    @Autowired
    private AggregatorService aggregatorService;

    @GetMapping("/unified-search")
    public Map<String, Object> unifiedSearch(
            @RequestParam(defaultValue = "*") String q,
            @RequestParam(defaultValue = "default") String sort) {
        return aggregatorService.unifiedSearch(q, sort);
    }
}
