package com.example.aggregator.service;

import com.example.aggregator.model.SearchResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class AggregatorService {

    @Value("${data.services.solr}")
    private String solrServiceUrl;

    @Value("${data.services.mysql}")
    private String mysqlServiceUrl;

    @Value("${data.services.mongo}")
    private String mongoServiceUrl;

    // ✨ NEW: Elastic URL
    @Value("${data.services.elastic}")
    private String elasticServiceUrl;

    @Autowired
    private Map<String, List<String>> synonymMap;

    private final RestTemplate restTemplate = new RestTemplate();

    public Map<String, Object> unifiedSearch(String query, String sort) {
        // Keep previous behavior for Solr/MySQL/Mongo:
        // when "*" -> send empty string after expansion
        if ("*".equals(query)) {
            query = "";
        }

        String expandedQuery = expandQuery(query);

        // ✨ For Elastic only: if original q was "*", pass "*" (its microservice returns nothing on blank)
        // NOTE: we detect this by checking the pre-expanded input, so compute it here:
        String elasticQuery = (expandedQuery == null || expandedQuery.isBlank()) ? "*" : expandedQuery;

        List<SearchResult> allResults = new ArrayList<>();
        Map<String, Integer> sourceCounts = new HashMap<>();
        Map<String, Map<String, Integer>> subsourceCounts = new HashMap<>();

        // Solr
        List<SearchResult> solrResults = fetchFromService(
                solrServiceUrl + "/api/search?query=" + urlEncode(expandedQuery), "solr");
        allResults.addAll(solrResults);
        updateCounts(sourceCounts, subsourceCounts, solrResults);

        // SQL
        List<SearchResult> sqlResults = fetchFromService(
                mysqlServiceUrl + "/api/search?query=" + urlEncode(expandedQuery), "mysql");
        allResults.addAll(sqlResults);
        updateCounts(sourceCounts, subsourceCounts, sqlResults);

        // Mongo
        List<SearchResult> mongoResults = fetchFromService(
                mongoServiceUrl + "/api/search?query=" + urlEncode(expandedQuery), "mongo");
        allResults.addAll(mongoResults);
        updateCounts(sourceCounts, subsourceCounts, mongoResults);

        // ✨ Elastic (added)
        List<SearchResult> elasticResults = fetchFromElastic(elasticQuery);
        allResults.addAll(elasticResults);
        updateCounts(sourceCounts, subsourceCounts, elasticResults);

        // Sorting (unchanged)
        sortResults(allResults, sort);

        Map<String, Object> response = new HashMap<>();
        response.put("results", allResults);
        response.put("sourceCounts", sourceCounts);
        response.put("subsourceCounts", subsourceCounts);

        return response;
    }

    private List<SearchResult> fetchFromService(String url, String source) {
        try {
            ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
                    url, HttpMethod.GET, null, new ParameterizedTypeReference<>() {});
            List<Map<String, Object>> items = response.getBody();
            if (items == null) return Collections.emptyList();

            List<SearchResult> results = new ArrayList<>();
            for (Map<String, Object> item : items) {
                SearchResult r = new SearchResult();
                String originalId = item.getOrDefault("id", UUID.randomUUID().toString()).toString();
                r.setId(source + "-" + originalId);

                String subsource = item.getOrDefault("source", source).toString().toLowerCase();
                r.setSource(source);
                r.setSubsource(subsource);

                if ("mongo".equals(source)) {
                    Map<String, Object> fields = (Map<String, Object>) item.get("fields");
                    if (fields == null) continue;

                    // Common timestamp
                    Object ts = item.get("timestamp");
                    if (ts != null) r.setTimestamp(ts.toString());

                    switch (subsource) {
                        case "books" -> {
                            Object title = fields.get("title");
                            r.setTitle(title != null ? title.toString() : "No Title");

                            Object author = fields.get("author");
                            String desc = author != null ? "Author: " + author.toString() : null;

                            Object subjects = fields.get("subjects");
                            if (subjects instanceof List<?> subjectList && !subjectList.isEmpty()) {
                                desc += "\nSubjects: " + String.join(", ",
                                        subjectList.stream().map(Object::toString).toList());
                            }

                            Object subjectKey = fields.get("subject_key");
                            if (subjectKey != null) {
                                desc += "\nCategory: " + subjectKey.toString();
                            }

                            r.setDescription(desc);
                        }

                        case "quotes" -> {
                            r.setTitle("Quote");
                            r.setDescription((fields.get("text") != null ? fields.get("text").toString() : ""));
                            Object quoteAuthor = fields.get("author");
                            if (quoteAuthor != null) r.setDescription(r.getDescription() + "\nBy: " + quoteAuthor);

                            Object tags = fields.get("tags");
                            if (tags instanceof List<?> list) {
                                r.setTags(String.join(", ", list.stream().map(Object::toString).toList()));
                            }
                        }

                        case "crypto" -> {
                            r.setTitle(fields.getOrDefault("name", "Crypto Coin").toString());
                            StringBuilder desc = new StringBuilder();

                            desc.append("Symbol: ").append(fields.getOrDefault("symbol", "")).append("\n");
                            desc.append("Price: ").append(fields.getOrDefault("price", "")).append("\n");
                            desc.append("Market Cap: ").append(fields.getOrDefault("market_cap", "")).append("\n");
                            desc.append("Volume: ").append(fields.getOrDefault("volume", "")).append("\n");
                            desc.append("Last Updated: ").append(fields.getOrDefault("last_updated", ""));

                            r.setDescription(desc.toString());
                        }

                        case "foodfacts" -> {
                            r.setTitle(fields.getOrDefault("name", "Food Item").toString());

                            StringBuilder desc = new StringBuilder();
                            desc.append("Brands: ").append(fields.getOrDefault("brands", "")).append("\n");
                            desc.append("Categories: ").append(fields.getOrDefault("categories", "")).append("\n");
                            desc.append("Ingredients: ").append(fields.getOrDefault("ingredients", "")).append("\n");

                            Object nutriments = fields.get("nutriments");
                            if (nutriments instanceof Map<?, ?> nutriMap) {
                                desc.append("Nutriments:\n");
                                for (Map.Entry<?, ?> entry : nutriMap.entrySet()) {
                                    desc.append(" - ").append(entry.getKey()).append(": ").append(entry.getValue()).append("\n");
                                }
                            }

                            r.setDescription(desc.toString());
                        }

                        case "universities" -> {
                            r.setTitle(fields.getOrDefault("name", "University").toString());
                            StringBuilder desc = new StringBuilder();

                            desc.append("Country: ").append(fields.getOrDefault("country", "")).append("\n");

                            Object domains = fields.get("domains");
                            if (domains instanceof List<?> list) {
                                desc.append("Domains: ").append(String.join(", ",
                                        list.stream().map(Object::toString).toList())).append("\n");
                            }

                            Object webPages = fields.get("web_pages");
                            if (webPages instanceof List<?> list) {
                                desc.append("Web Pages: ").append(String.join(", ",
                                        list.stream().map(Object::toString).toList()));
                            }

                            r.setDescription(desc.toString());
                        }

                        default -> {
                            r.setTitle(fields.getOrDefault("title", "Unknown").toString());
                            r.setDescription("No detailed formatter found.");
                        }
                    }
                } else {
                    // Solr & SQL logic (kept exactly as you had it)

                    // Title
                    Object rawTitle = item.get("title");
                    if (rawTitle == null) rawTitle = item.get("title_txt");
                    if (rawTitle == null) rawTitle = item.get("name");
                    if (rawTitle instanceof List<?> list && !list.isEmpty()) {
                        r.setTitle(list.get(0).toString());
                    } else if (rawTitle != null) {
                        r.setTitle(rawTitle.toString());
                    } else {
                        r.setTitle("No Title");
                    }

                    // Description / Summary / Plot
                    Object plot = item.get("plot");
                    Object summary = item.get("summary");
                    if (summary == null) summary = item.get("summary_txt");
                    Object description = item.get("description");

                    if (plot != null) {
                        if (plot instanceof List<?> list && !list.isEmpty()) {
                            r.setDescription(list.get(0).toString());
                        } else {
                            r.setDescription(plot.toString());
                        }
                    } else if (summary != null) {
                        if (summary instanceof List<?> list && !list.isEmpty()) {
                            r.setDescription(list.get(0).toString());
                        } else {
                            r.setDescription(summary.toString());
                        }
                    } else if (description != null) {
                        if (description instanceof List<?> list && !list.isEmpty()) {
                            r.setDescription(list.get(0).toString());
                        } else {
                            r.setDescription(description.toString());
                        }
                    }

                    // Timestamp
                    Object ts = item.get("timestamp");
                    if (ts == null) ts = item.get("timestamp_dt");
                    if (ts == null) ts = item.get("date_dt");
                    if (ts != null) r.setTimestamp(ts.toString());

                    // URL
                    Object urlObj = item.get("url");
                    if (urlObj == null) urlObj = item.get("url_s");
                    if (urlObj == null) urlObj = item.get("link");
                    if (urlObj != null) r.setUrl(urlObj.toString());
                }

                if (item.get("votes") instanceof Number votes) r.setVotes(votes.intValue());
                if (item.get("price") != null) r.setPrice(item.get("price").toString());
                if (item.get("tags") != null) r.setTags(item.get("tags").toString());

                results.add(r);
            }

            return results;
        } catch (Exception e) {
            System.out.println("Error fetching from " + source + ": " + e.getMessage());
            return Collections.emptyList();
        }
    }

    // ✨ NEW: Elastic fetch (compatible with your elastic-microservice response)
    @SuppressWarnings("unchecked")
    private List<SearchResult> fetchFromElastic(String expandedQuery) {
        try {
            Map<String, Object> payload = restTemplate.getForObject(
                    elasticServiceUrl + "/api/search?query=" + urlEncode(expandedQuery),
                    Map.class
            );
            if (payload == null) return Collections.emptyList();

            List<SearchResult> out = new ArrayList<>();

            // designs
            List<Map<String, Object>> designs = (List<Map<String, Object>>) payload.getOrDefault("designs", Collections.emptyList());
            for (Map<String, Object> d : designs) {
                SearchResult r = new SearchResult();
                r.setId("elastic-" + Objects.toString(d.getOrDefault("id", UUID.randomUUID().toString())));
                r.setSource("elastic");
                r.setSubsource("designs");
                r.setTitle(Objects.toString(d.getOrDefault("title", "Design")));
                StringBuilder desc = new StringBuilder();
                if (d.get("description") != null) desc.append(d.get("description"));
                if (d.get("image_url") != null) desc.append(desc.length() > 0 ? "\n" : "").append("Image: ").append(d.get("image_url"));
                r.setDescription(desc.length() > 0 ? desc.toString() : null);
                if (d.get("link") != null) r.setUrl(d.get("link").toString());
                if (d.get("timestamp") != null) r.setTimestamp(d.get("timestamp").toString());
                out.add(r);
            }

            // jobs
            List<Map<String, Object>> jobs = (List<Map<String, Object>>) payload.getOrDefault("jobs", Collections.emptyList());
            for (Map<String, Object> j : jobs) {
                SearchResult r = new SearchResult();
                r.setId("elastic-" + UUID.randomUUID());
                r.setSource("elastic");
                r.setSubsource("jobs");
                String title = Objects.toString(j.getOrDefault("title", "Job"));
                String company = Objects.toString(j.getOrDefault("company", ""));
                r.setTitle(company.isEmpty() ? title : (title + " @ " + company));
                StringBuilder desc = new StringBuilder();
                if (j.get("location") != null) desc.append("Location: ").append(j.get("location"));
                if (j.get("tags") instanceof List<?> tags && !tags.isEmpty()) {
                    if (desc.length() > 0) desc.append("\n");
                    desc.append("Tags: ").append(String.join(", ", tags.stream().map(Object::toString).toList()));
                }
                if (j.get("description") != null) {
                    if (desc.length() > 0) desc.append("\n");
                    desc.append(j.get("description").toString());
                }
                r.setDescription(desc.length() > 0 ? desc.toString() : null);
                if (j.get("link") != null) r.setUrl(j.get("link").toString());
                out.add(r);
            }

            // games
            List<Map<String, Object>> games = (List<Map<String, Object>>) payload.getOrDefault("games", Collections.emptyList());
            for (Map<String, Object> g : games) {
                SearchResult r = new SearchResult();
                r.setId("elastic-" + UUID.randomUUID());
                r.setSource("elastic");
                r.setSubsource("games");
                r.setTitle(Objects.toString(g.getOrDefault("name", "Game")));
                StringBuilder desc = new StringBuilder();
                if (g.get("developer") != null) desc.append("Developer: ").append(g.get("developer"));
                if (g.get("publisher") != null) {
                    if (desc.length() > 0) desc.append("\n");
                    desc.append("Publisher: ").append(g.get("publisher"));
                }
                if (g.get("description") != null) {
                    if (desc.length() > 0) desc.append("\n");
                    desc.append(g.get("description").toString());
                }
                if (g.get("tags") instanceof List<?> tags && !tags.isEmpty()) {
                    if (desc.length() > 0) desc.append("\n");
                    desc.append("Tags: ").append(String.join(", ", tags.stream().map(Object::toString).toList()));
                }
                r.setDescription(desc.length() > 0 ? desc.toString() : null);
                if (g.get("url") != null) r.setUrl(g.get("url").toString());
                if (g.get("timestamp") != null) r.setTimestamp(g.get("timestamp").toString());
                out.add(r);
            }

            return out;
        } catch (Exception e) {
            System.out.println("Error fetching from elastic: " + e.getMessage());
            return Collections.emptyList();
        }
    }

    private void updateCounts(Map<String, Integer> sourceCounts,
                              Map<String, Map<String, Integer>> subsourceCounts,
                              List<SearchResult> results) {
        for (SearchResult r : results) {
            String source = r.getSource();
            String subsource = r.getSubsource();

            sourceCounts.put(source, sourceCounts.getOrDefault(source, 0) + 1);

            subsourceCounts.putIfAbsent(source, new HashMap<>());
            Map<String, Integer> subs = subsourceCounts.get(source);
            subs.put(subsource, subs.getOrDefault(subsource, 0) + 1);
        }
    }

    private void sortResults(List<SearchResult> results, String sort) {
        if ("date-desc".equalsIgnoreCase(sort)) {
            results.sort(Comparator.comparing(SearchResult::getTimestamp, Comparator.nullsLast(Comparator.reverseOrder())));
        } else if ("date-asc".equalsIgnoreCase(sort)) {
            results.sort(Comparator.comparing(SearchResult::getTimestamp, Comparator.nullsLast(Comparator.naturalOrder())));
        } else if ("popularity".equalsIgnoreCase(sort)) {
            results.sort(Comparator.comparing(SearchResult::getVotes, Comparator.nullsLast(Comparator.reverseOrder())));
        }
    }

    private String urlEncode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }

    private String expandQuery(String query) {
        List<String> terms = new ArrayList<>();
        String[] tokens = (query == null ? "" : query).toLowerCase().split("\\s+");
        for (String token : tokens) {
            if (token.isBlank()) continue;
            terms.add(token);
            if (synonymMap.containsKey(token)) {
                terms.addAll(synonymMap.get(token));
            }
        }
        return String.join(" ", terms);
    }
}

