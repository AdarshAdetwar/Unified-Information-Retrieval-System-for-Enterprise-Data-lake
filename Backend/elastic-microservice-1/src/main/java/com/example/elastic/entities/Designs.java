package com.example.elastic.entities;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(indexName = "designs")
public class Designs {

    @Id
    private String id;

    private String title;
    private String description;
    private String image_url;
    private String link;
    private String timestamp;
}
