package com.example.solr.controller;

import com.example.solr.service.SolrService;
import com.example.solr.model.SolrDocument;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.concurrent.ExecutionException;

@RestController
@RequestMapping("/api")
public class SolrController {

    @Autowired
    private SolrService solrService;

    @GetMapping("/search")
    public ResponseEntity<List<SolrDocument>> search(
            @RequestParam String query,
            @RequestParam(required = false) String cores) {
        try {
            List<String> coreList = cores != null ? List.of(cores.split(",")) : 
                List.of("movies", "news", "reddit", "telegram_core");
            List<SolrDocument> results = solrService.searchAllCores(query, coreList).get();
            return ResponseEntity.ok(results);
        } catch (InterruptedException | ExecutionException e) {
            return ResponseEntity.status(500).body(null);
        }
    }
}
