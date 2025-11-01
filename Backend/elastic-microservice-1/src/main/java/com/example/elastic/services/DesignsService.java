package com.example.elastic.services;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.ElasticsearchException;
import co.elastic.clients.elasticsearch._types.query_dsl.*;
import co.elastic.clients.elasticsearch.core.IndexRequest;
import co.elastic.clients.elasticsearch.core.IndexResponse;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.json.JsonData;

import com.example.elastic.entities.Designs;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.LocalDate;
import java.time.Year;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class DesignsService {

    private static final String INDEX_NAME = "designs";
    private static final int DEFAULT_SIZE = 200;

    private final ElasticsearchClient elasticsearchClient;

    @Autowired
    public DesignsService(ElasticsearchClient elasticsearchClient) {
        this.elasticsearchClient = elasticsearchClient;
    }

    /* -------------------- CRUD -------------------- */

    public String saveDesign(Designs design) {
        try {
            IndexRequest<Designs> request = IndexRequest.of(i -> i
                .index(INDEX_NAME)
                .document(design)
            );
            IndexResponse response = elasticsearchClient.index(request);
            return response.id();
        } catch (Exception e) {
            throw new RuntimeException("Failed to save design to Elasticsearch", e);
        }
    }

    public List<Designs> getAllDesigns() {
        try {
            SearchRequest request = SearchRequest.of(s -> s
                .index(INDEX_NAME)
                .size(DEFAULT_SIZE)
                .query(q -> q.matchAll(m -> m))
            );
            SearchResponse<Designs> response = elasticsearchClient.search(request, Designs.class);
            return response.hits().hits().stream()
                .map(Hit::source)
                .collect(Collectors.toList());
        } catch (IOException e) {
            e.printStackTrace();
            return Collections.emptyList();
        }
    }

    /* -------------------- PARTIAL + FUZZY (title, description) -------------------- */

    public List<Designs> searchByTitle(String title) {
        return searchByFieldPartialAndFuzzy("title", title);
    }

    public List<Designs> searchByDescription(String description) {
        return searchByFieldPartialAndFuzzy("description", description);
    }

    /* -------------------- SMART DATE SEARCH (timestamp) -------------------- */

    public List<Designs> searchByTimestamp(String ts) {
        if (ts == null || ts.isBlank()) return Collections.emptyList();

        // Try YYYY-MM-DD
        if (Patterns.YYYY_MM_DD.matcher(ts).matches()) {
            try {
                LocalDate day = LocalDate.parse(ts, DateTimeFormatter.ISO_LOCAL_DATE);
                String gte = day.toString();
                String lt  = day.plusDays(1).toString();
                return runRangeDateSearch("timestamp", gte, lt);
            } catch (Exception ignore) { /* fall through */ }
        }

        // Try YYYY-MM
        if (Patterns.YYYY_MM.matcher(ts).matches()) {
            try {
                YearMonth ym = YearMonth.parse(ts);
                String gte = ym.atDay(1).toString();
                String lt  = ym.plusMonths(1).atDay(1).toString();
                return runRangeDateSearch("timestamp", gte, lt);
            } catch (Exception ignore) { /* fall through */ }
        }

        // Try YYYY
        if (Patterns.YYYY.matcher(ts).matches()) {
            try {
                Year y = Year.parse(ts);
                String gte = y.atDay(1).toString();                  // YYYY-01-01
                String lt  = y.plusYears(1).atDay(1).toString();     // next year-01-01
                return runRangeDateSearch("timestamp", gte, lt);
            } catch (Exception ignore) { /* fall through */ }
        }

        // If not a clean date prefix, try wildcard on keyword (if timestamp indexed as text/keyword)
        // This handles cases like "2025-08T16" etc.
        try {
            return runWildcardSearch("timestamp.keyword", ts.toLowerCase(Locale.ROOT), DEFAULT_SIZE);
        } catch (ElasticsearchException ex) {
            // fallback: try base field, in case timestamp is actually text
            try {
                return runWildcardSearch("timestamp", ts.toLowerCase(Locale.ROOT), DEFAULT_SIZE);
            } catch (Exception ex2) {
                ex2.printStackTrace();
                return Collections.emptyList();
            }
        } catch (IOException e) {
            e.printStackTrace();
            return Collections.emptyList();
        }
    }

    /* --------- Fuzzy-only (optional, if you still need these) --------- */

    public List<Designs> searchByTitleFuzzy(String title) {
        return searchByFieldFuzzyOnly("title", title);
    }

    public List<Designs> searchByDescriptionFuzzy(String description) {
        return searchByFieldFuzzyOnly("description", description);
    }

    public List<Designs> searchByTimestampFuzzy(String timestamp) {
        // Only useful if timestamp is indexed as text; otherwise date fields don’t support fuzzy.
        return searchByFieldFuzzyOnly("timestamp", timestamp);
    }

    /* -------------------- Helpers -------------------- */

    private List<Designs> searchByFieldPartialAndFuzzy(String field, String value) {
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

    private List<Designs> searchByFieldFuzzyOnly(String field, String value) {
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

    private List<Designs> runSearch(Query q, int size) throws IOException {
        SearchResponse<Designs> response = elasticsearchClient.search(s -> s
            .index(INDEX_NAME)
            .size(size)
            .query(q), Designs.class);
        return response.hits().hits().stream().map(Hit::source).collect(Collectors.toList());
    }

    private List<Designs> safeRunSearch(Query q, int size) {
        try {
            return runSearch(q, size);
        } catch (IOException e) {
            e.printStackTrace();
            return Collections.emptyList();
        }
    }

    private List<Designs> runWildcardSearch(String fieldForQuery, String needleRaw, int size) throws IOException {
        Query q = WildcardQuery.of(w -> w
            .field(fieldForQuery)
            .wildcard("*" + needleRaw + "*")
            .caseInsensitive(true)
        )._toQuery();

        SearchResponse<Designs> response = elasticsearchClient.search(s -> s
            .index(INDEX_NAME)
            .size(size)
            .query(q), Designs.class);

        return response.hits().hits().stream().map(Hit::source).collect(Collectors.toList());
    }

    private List<Designs> runRangeDateSearch(String field, String gteIso, String ltIso) {
        try {
            Query q = RangeQuery.of(r -> r
                .field(field)
                .gte(JsonData.of(gteIso))
                .lt(JsonData.of(ltIso))
            )._toQuery();
            return runSearch(q, DEFAULT_SIZE);
        } catch (Exception e) {
            e.printStackTrace();
            return Collections.emptyList();
        }
    }

    /* ------------ patterns ------------ */
    private static final class Patterns {
        static final Pattern YYYY        = Pattern.compile("^\\d{4}$");
        static final Pattern YYYY_MM     = Pattern.compile("^\\d{4}-\\d{2}$");
        static final Pattern YYYY_MM_DD  = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}$");
    }
}
