package com.example.mongo.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Date;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document
public class MongoDocument {
    @Id
    private String id;

    private Date timestamp;
    private String source;

    // Holds all other dynamic fields from MongoDB
    private Map<String, Object> fields;
}
