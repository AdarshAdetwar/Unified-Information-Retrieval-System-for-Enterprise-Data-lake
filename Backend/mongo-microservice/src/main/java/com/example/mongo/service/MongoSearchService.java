package com.example.mongo.service;

import com.example.mongo.model.MongoDocument;
import org.bson.Document;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class MongoSearchService {

    @Autowired
    private MongoTemplate mongoTemplate;

    private static final List<String> collections = Arrays.asList(
        "books", "crypto", "foodfacts", "quotes", "universities"
    );

    public List<MongoDocument> search(String query) {
        List<MongoDocument> allResults = new ArrayList<>();

        for (String collection : collections) {
            Query dbQuery = new Query();

            // Generic search: look in multiple common fields
            if (query == null || query.isEmpty()) {
                // Match all documents if query is empty
                dbQuery.addCriteria(new Criteria());
            } else {
                dbQuery.addCriteria(
                    new Criteria().orOperator(
                        Criteria.where("title").regex(".*" + query + ".*", "i"),
                        Criteria.where("text").regex(".*" + query + ".*", "i"),
                        Criteria.where("name").regex(".*" + query + ".*", "i"),
                        Criteria.where("symbol").regex(".*" + query + ".*", "i"),
                        Criteria.where("authors").regex(".*" + query + ".*", "i"),
                        Criteria.where("brands").regex(".*" + query + ".*", "i"),
                        Criteria.where("categories").regex(".*" + query + ".*", "i"),
                        Criteria.where("country").regex(".*" + query + ".*", "i")
                    )
                );
            }

            // Fetch as raw BSON documents
            List<Document> foundDocs = mongoTemplate.find(dbQuery, Document.class, collection);

            for (Document rawDoc : foundDocs) {
                MongoDocument mappedDoc = new MongoDocument();

                // Map standard fields
                if (rawDoc.getObjectId("_id") != null) {
                    mappedDoc.setId(rawDoc.getObjectId("_id").toString());
                }
                if (rawDoc.getDate("timestamp") != null) {
                    mappedDoc.setTimestamp(rawDoc.getDate("timestamp"));
                }

                mappedDoc.setSource(collection);

                // Remove system fields before putting into dynamic map
                rawDoc.remove("_id");
                rawDoc.remove("timestamp");

                // Store all remaining fields dynamically
                mappedDoc.setFields(new LinkedHashMap<>(rawDoc));

                allResults.add(mappedDoc);
            }
        }

        return allResults;
    }
}
