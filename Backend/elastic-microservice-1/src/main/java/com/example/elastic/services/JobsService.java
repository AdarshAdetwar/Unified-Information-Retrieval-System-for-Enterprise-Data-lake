package com.example.elastic.services;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.ElasticsearchException;
import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.MatchQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch._types.query_dsl.WildcardQuery;
import co.elastic.clients.elasticsearch.core.IndexRequest;
import co.elastic.clients.elasticsearch.core.IndexResponse;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import com.example.elastic.entities.Jobs;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
public class JobsService {

    private static final String INDEX_NAME = "jobs";
    private static final int DEFAULT_SIZE = 200;

    private final ElasticsearchClient elasticsearchClient;

    @Autowired
    public JobsService(ElasticsearchClient elasticsearchClient) {
        this.elasticsearchClient = elasticsearchClient;
    }

    /* -------------------- CRUD -------------------- */

    public String saveJob(Jobs job) {
        try {
            IndexRequest<Jobs> request = IndexRequest.of(i -> i
                .index(INDEX_NAME)
                .document(job)
            );
            IndexResponse response = elasticsearchClient.index(request);
            return response.id();
        } catch (Exception e) {
            throw new RuntimeException("Failed to save job to Elasticsearch", e);
        }
    }

    public List<Jobs> getAllJobs() {
        try {
            SearchRequest request = SearchRequest.of(s -> s
                .index(INDEX_NAME)
                .size(DEFAULT_SIZE)
                .query(q -> q.matchAll(m -> m))
            );
            SearchResponse<Jobs> response = elasticsearchClient.search(request, Jobs.class);
            return response.hits().hits().stream()
                .map(Hit::source)
                .collect(Collectors.toList());
        } catch (IOException e) {
            e.printStackTrace();
            return Collections.emptyList();
        }
    }

    /* -------------------- PARTIAL + FUZZY SEARCH -------------------- */
    // Each method below performs CONTAINS (wildcard) + FUZZY (typo tolerant).

    public List<Jobs> searchJobsByTitle(String title) {
        return searchByFieldPartialAndFuzzy("title", title);
    }

    public List<Jobs> searchJobsByCompany(String company) {
        return searchByFieldPartialAndFuzzy("company", company);
    }

    public List<Jobs> searchJobsByLocation(String location) {
        return searchByFieldPartialAndFuzzy("location", location);
    }

    public List<Jobs> searchJobsByTag(String tag) {
        return searchByFieldPartialAndFuzzy("tags", tag);
    }

    /* -------- Optional: fuzzy-only endpoints if you still need them -------- */
    public List<Jobs> searchJobsByTitleFuzzy(String title) {
        return searchByFieldFuzzyOnly("title", title);
    }

    public List<Jobs> searchJobsByCompanyFuzzy(String company) {
        return searchByFieldFuzzyOnly("company", company);
    }

    public List<Jobs> searchJobsByLocationFuzzy(String location) {
        return searchByFieldFuzzyOnly("location", location);
    }

    public List<Jobs> searchJobsByTagFuzzy(String tag) {
        return searchByFieldFuzzyOnly("tags", tag);
    }

    /* -------------------- Helpers -------------------- */

    /**
     * Combined query: wildcard contains (case-insensitive) OR fuzzy match.
     * Tries field.keyword first (ideal); if missing, falls back to base field.
     */
    private List<Jobs> searchByFieldPartialAndFuzzy(String field, String value) {
        if (value == null || value.isBlank()) return Collections.emptyList();

        String needleLower = value.toLowerCase(Locale.ROOT).trim();
        String keywordField = field + ".keyword";

        try {
            Query q = combineWildcardAndFuzzy(keywordField, field, needleLower, value);
            return runSearch(q, DEFAULT_SIZE);
        } catch (ElasticsearchException e) {
            // e.g., keyword subfield missing -> fall back to base field for wildcard
            Query q = combineWildcardAndFuzzy(field, field, needleLower, value);
            return safeRunSearch(q, DEFAULT_SIZE);
        } catch (IOException io) {
            io.printStackTrace();
            return Collections.emptyList();
        }
    }

    /** Fuzzy-only helper (kept for parity). */
    private List<Jobs> searchByFieldFuzzyOnly(String field, String value) {
        if (value == null || value.isBlank()) return Collections.emptyList();
        try {
            Query fuzzy = MatchQuery.of(m -> m
                .field(field)
                .query(value)
                .fuzziness("AUTO")
            )._toQuery();
            return runSearch(fuzzy, DEFAULT_SIZE);
        } catch (IOException e) {
            e.printStackTrace();
            return Collections.emptyList();
        }
    }

    private Query combineWildcardAndFuzzy(String fieldForWildcard, String fieldForFuzzy, String lowerNeedle, String rawNeedle) {
        Query wildcard = WildcardQuery.of(w -> w
            .field(fieldForWildcard)
            .wildcard("*" + lowerNeedle + "*")
            .caseInsensitive(true)
        )._toQuery();

        Query fuzzy = MatchQuery.of(m -> m
            .field(fieldForFuzzy)
            .query(rawNeedle)
            .fuzziness("AUTO")
        )._toQuery();

        return BoolQuery.of(b -> b
            .should(wildcard)
            .should(fuzzy)
            .minimumShouldMatch("1")
        )._toQuery();
    }

    private List<Jobs> runSearch(Query q, int size) throws IOException {
        SearchResponse<Jobs> response = elasticsearchClient.search(s -> s
            .index(INDEX_NAME)
            .size(size)
            .query(q), Jobs.class);
        return response.hits().hits().stream().map(Hit::source).collect(Collectors.toList());
    }

    private List<Jobs> safeRunSearch(Query q, int size) {
        try {
            return runSearch(q, size);
        } catch (IOException e) {
            e.printStackTrace();
            return Collections.emptyList();
        }
    }
}

