package com.example.elastic.services;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.ElasticsearchException;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch._types.query_dsl.WildcardQuery;
import co.elastic.clients.elasticsearch.core.IndexRequest;
import co.elastic.clients.elasticsearch.core.IndexResponse;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import com.example.elastic.entities.Games;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
public class GamesService {

    private static final String INDEX_NAME = "games";
    private static final int DEFAULT_SIZE = 200;

    private final ElasticsearchClient elasticsearchClient;

    @Autowired
    public GamesService(ElasticsearchClient elasticsearchClient) {
        this.elasticsearchClient = elasticsearchClient;
    }

    /* -------------------- CRUD -------------------- */

    public String saveGame(Games game) {
        try {
            IndexRequest<Games> request = IndexRequest.of(i -> i
                .index(INDEX_NAME)
                .document(game)
            );
            IndexResponse response = elasticsearchClient.index(request);
            return response.id();
        } catch (Exception e) {
            throw new RuntimeException("Failed to save game to Elasticsearch", e);
        }
    }

    public List<Games> getAllGames() {
        try {
            SearchRequest request = SearchRequest.of(s -> s
                .index(INDEX_NAME)
                .size(DEFAULT_SIZE)
                .query(q -> q.matchAll(m -> m))
            );
            SearchResponse<Games> response = elasticsearchClient.search(request, Games.class);
            return response.hits().hits().stream()
                .map(Hit::source)
                .collect(Collectors.toList());
        } catch (IOException e) {
            e.printStackTrace();
            return Collections.emptyList();
        }
    }

    /* -------------------- PARTIAL (CONTAINS) SEARCH -------------------- */

    // Public search APIs used by your controller
    public List<Games> searchGamesByNameFuzzy(String name) {
        return searchByFieldContains("name", name);
    }

    public List<Games> searchGamesByDeveloper(String developer) {
        return searchByFieldContains("developer", developer);
    }

    public List<Games> searchGamesByPublisher(String publisher) {
        return searchByFieldContains("publisher", publisher);
    }

    public List<Games> searchGamesByTags(String tag) {
        return searchByFieldContains("tags", tag);
    }

    /**
     * Core helper: partial/contains search on a single field.
     * 1) Tries wildcard on field.keyword (ideal for contains).
     * 2) If the keyword subfield doesn't exist, falls back to the base field.
     * Uses case-insensitive matching.
     */
    private List<Games> searchByFieldContains(String field, String value) {
        if (value == null || value.isBlank()) {
            return Collections.emptyList();
        }

        String needle = value.toLowerCase(Locale.ROOT).trim();
        String keywordField = field + ".keyword";

        // First attempt: wildcard on keyword subfield
        try {
            return runWildcardSearch(keywordField, needle, DEFAULT_SIZE);
        } catch (ElasticsearchException ex) {
            // Fall back if keyword subfield is missing or incompatible
            // (e.g., "field [name.keyword] not found")
            return fallbackWildcardOnBaseField(field, needle);
        } catch (IOException io) {
            io.printStackTrace();
            return Collections.emptyList();
        }
    }

    private List<Games> fallbackWildcardOnBaseField(String baseField, String needle) {
        try {
            return runWildcardSearch(baseField, needle, DEFAULT_SIZE);
        } catch (Exception e) {
            e.printStackTrace();
            return Collections.emptyList();
        }
    }

    private List<Games> runWildcardSearch(String fieldForQuery, String needle, int size) throws IOException {
        Query q = WildcardQuery.of(w -> w
            .field(fieldForQuery)
            .wildcard("*" + needle + "*")
            .caseInsensitive(true)
        )._toQuery();

        SearchResponse<Games> response = elasticsearchClient.search(s -> s
            .index(INDEX_NAME)
            .size(size)
            .query(q), Games.class);

        return response.hits().hits().stream()
            .map(Hit::source)
            .collect(Collectors.toList());
    }
}
