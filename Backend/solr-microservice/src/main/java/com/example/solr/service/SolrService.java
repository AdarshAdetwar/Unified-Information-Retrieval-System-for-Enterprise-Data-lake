package com.example.solr.service;

import com.example.solr.model.SolrDocument;
import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.SolrQuery;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.apache.solr.common.SolrDocumentList;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Service
public class SolrService {

    @Autowired
    private SolrClient solrClient;

    /**
     * Search a single Solr core asynchronously
     */
    public CompletableFuture<List<SolrDocument>> searchCoreAsync(String core, String query) {
        return CompletableFuture.supplyAsync(() -> {
            List<SolrDocument> documents = new ArrayList<>();
            try {
                long start = System.currentTimeMillis();
                System.out.println("Querying core: " + core + " with query: " + query);

                // ✅ Contains search (*query*) so "UK" matches "This is the UK"
                String solrQueryStr = "*" + query + "*";

                SolrQuery solrQuery = new SolrQuery();
                solrQuery.setQuery("(title_txt:" + solrQueryStr + ") OR (text_txt:" + solrQueryStr + ")");

                // ⚡ Limit results for speed
                solrQuery.setRows(100);   // fetch up to 100 per core

                // ⚡ Fetch only needed fields
                solrQuery.addField("id,title_txt,text_txt,url_s,timestamp_dt,genre_txt,plot_txt,actors_txt," +
                                   "summary_txt,author_s,score_i,date_dt,sender_s");

                QueryResponse response = solrClient.query(core, solrQuery);
                SolrDocumentList results = response.getResults();

                long elapsed = System.currentTimeMillis() - start;
                System.out.println("Found " + results.getNumFound() + " docs in core " + core + " (query took " + elapsed + " ms)");

                for (org.apache.solr.common.SolrDocument doc : results) {
                    SolrDocument solrDoc = new SolrDocument();
                    solrDoc.setId(getStringField(doc, "id"));
                    solrDoc.setTitle(getListField(doc, "title_txt", getListField(doc, "text_txt", new ArrayList<>())));
                    solrDoc.setUrl(getStringField(doc, "url_s"));
                    solrDoc.setTimestamp((Date) getField(doc, "timestamp_dt"));
                    solrDoc.setGenre(getListField(doc, "genre_txt", null));
                    solrDoc.setPlot(getListField(doc, "plot_txt", null));
                    solrDoc.setActors(getListField(doc, "actors_txt", null));
                    solrDoc.setSummary(getListField(doc, "summary_txt", null));
                    solrDoc.setAuthor(getStringField(doc, "author_s"));

                    // ✅ Safe score casting
                    Object scoreVal = getField(doc, "score_i");
                    solrDoc.setScore(scoreVal != null ? Integer.parseInt(scoreVal.toString()) : null);

                    solrDoc.setDate((Date) getField(doc, "date_dt"));
                    solrDoc.setSender(getStringField(doc, "sender_s"));

                    // ✅ Set source as core name
                    solrDoc.setSource(core);

                    solrDoc.setText(getListField(doc, "text_txt", null));
                    documents.add(solrDoc);
                }
            } catch (Exception e) {
                System.out.println("Error querying core " + core + ": " + e.getMessage());
                e.printStackTrace();
            }
            return documents;
        });
    }

    /**
     * Search across multiple cores asynchronously
     */
    public CompletableFuture<List<SolrDocument>> searchAllCores(String query, List<String> cores) {
        List<CompletableFuture<List<SolrDocument>>> futures = new ArrayList<>();

        for (String core : cores) {
            futures.add(searchCoreAsync(core, query));
        }

        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
                .thenApply(v -> {
                    List<SolrDocument> allResults = new ArrayList<>();
                    for (CompletableFuture<List<SolrDocument>> future : futures) {
                        try {
                            allResults.addAll(future.get());
                        } catch (Exception e) {
                            System.out.println("Error combining results: " + e.getMessage());
                            e.printStackTrace();
                        }
                    }
                    return allResults;
                });
    }

    // ===== Helper methods =====
    private Object getField(org.apache.solr.common.SolrDocument doc, String fieldName) {
        return doc.getFieldValue(fieldName) != null ? doc.getFieldValue(fieldName) : null;
    }

    private String getStringField(org.apache.solr.common.SolrDocument doc, String fieldName) {
        Object value = getField(doc, fieldName);
        return value != null ? value.toString() : "";
    }

    private List<String> getListField(org.apache.solr.common.SolrDocument doc, String fieldName, List<String> defaultValue) {
        Object value = getField(doc, fieldName);
        if (value == null) {
            return defaultValue != null ? defaultValue : new ArrayList<>();
        }
        if (value instanceof Collection<?>) {
            List<String> result = new ArrayList<>();
            for (Object item : (Collection<?>) value) {
                if (item != null) {
                    result.add(item.toString());
                }
            }
            return result;
        } else if (value instanceof String) {
            return new ArrayList<>(List.of((String) value));
        }
        return defaultValue != null ? defaultValue : new ArrayList<>();
    }
}
