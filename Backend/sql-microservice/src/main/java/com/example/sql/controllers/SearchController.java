package com.example.sql.controllers;

import com.example.sql.entities.*;
import com.example.sql.repositories.*;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@CrossOrigin(origins = "*")   // Allow all origins (frontend + aggregator)
@RestController
@RequestMapping("/api/search")
public class SearchController {

    @Autowired
    private MyntraProductRepository myntraRepo;

    @Autowired
    private SnapdealProductRepository snapdealRepo;

    @Autowired
    private StackOverflowQuestionRepository stackRepo;

    @Autowired
    private W3schoolRepository w3schoolRepo;

    @GetMapping
    public ResponseEntity<?> unifiedSearch(@RequestParam String query,
                                           @RequestParam(required = false) Integer limit) {
        try {
            Set<Map<String, Object>> resultsSet = new LinkedHashSet<>();

            if ("*".equals(query)) {
                // ✅ Return all rows
                addResults(resultsSet, myntraRepo.findAll(), "myntra");
                addResults(resultsSet, snapdealRepo.findAll(), "snapdeal");
                addResults(resultsSet, stackRepo.findAll(), "stackoverflow");
                addResults(resultsSet, w3schoolRepo.findAll(), "w3school");
            } else {
                String[] tokens = query.toLowerCase().split("\\s+");
                for (String token : tokens) {
                    addResults(resultsSet, myntraRepo.searchInAllFields(token), "myntra");
                    addResults(resultsSet, snapdealRepo.searchInAllFields(token), "snapdeal");
                    addResults(resultsSet, stackRepo.searchInAllFields(token), "stackoverflow");
                    addResults(resultsSet, w3schoolRepo.searchInAllFields(token), "w3school");
                }
            }

            List<Map<String, Object>> results = new ArrayList<>(resultsSet);

            // Sort StackOverflow by votes
            results.sort((a, b) -> {
                if ("stackoverflow".equals(a.get("source")) && "stackoverflow".equals(b.get("source"))) {
                    Integer votesA = (Integer) a.getOrDefault("votes", 0);
                    Integer votesB = (Integer) b.getOrDefault("votes", 0);
                    return votesB.compareTo(votesA);
                }
                return 0;
            });

            // ✅ Only apply limit if user passed it
            if (limit != null) {
                results = results.stream().limit(limit).toList();
            }

            return ResponseEntity.ok(results);

        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of(
                    "error", "Search failed",
                    "message", e.getMessage()
            ));
        }
    }

    private void addResults(Set<Map<String, Object>> results, List<?> items, String source) {
        if (items == null) return;

        for (Object item : items) {
            Map<String, Object> result = new HashMap<>();
            result.put("source", source);

            if (item instanceof MyntraProduct p) {
                result.put("id", p.getId());
                result.put("title", p.getTitle());
                result.put("description", p.getDescription());
                result.put("price", p.getPrice());
                result.put("link", p.getLink());
                result.put("scraped_at", p.getScraped_at());
            } else if (item instanceof SnapdealProduct p) {
                result.put("id", p.getId());
                result.put("title", p.getTitle());
                result.put("description", p.getDescription());
                result.put("price", p.getPrice());
                result.put("link", p.getLink());
                result.put("scraped_at", p.getScraped_at());
            } else if (item instanceof StackOverflow q) {
                result.put("id", q.getId());
                result.put("title", q.getTitle());
                result.put("description", q.getDescription());
                result.put("link", q.getLink());
                result.put("votes", q.getVotes());
                result.put("tags", q.getTags());
            } else if (item instanceof W3school t) {
                result.put("id", t.getId());
                result.put("title", t.getTitle());
                result.put("description", t.getDescription());
                result.put("link", t.getLink());
            }

            results.add(result); // ✅ Uses Set to avoid duplicates
        }
    }
}
