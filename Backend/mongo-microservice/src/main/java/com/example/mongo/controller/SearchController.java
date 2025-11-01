package com.example.mongo.controller;

import com.example.mongo.model.MongoDocument;
import com.example.mongo.service.MongoSearchService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class SearchController {

    @Autowired
    private MongoSearchService mongoSearchService;

    @GetMapping("/search")
    public List<MongoDocument> search(@RequestParam("query") String query) {
        return mongoSearchService.search(query);
    }
}
