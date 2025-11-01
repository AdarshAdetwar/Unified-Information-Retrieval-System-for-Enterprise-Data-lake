package com.example.aggregator.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SearchResult {
    private String id;
    private String title;
    private String description;
    private String url;
    private String source;
    private String subsource;
    private String timestamp;
    private String price;
    private String tags;
    private Integer votes;

    // Optional (used when Solr subsource is telegram)
    private String sender;
    private String text;
}
