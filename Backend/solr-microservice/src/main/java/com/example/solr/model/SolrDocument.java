
package com.example.solr.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.solr.client.solrj.beans.Field;

import java.util.Date;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SolrDocument {
    @Field("id")
    private String id;

    @Field("title_txt")
    private List<String> title;

    @Field("url_s")
    private String url;

    @Field("timestamp_dt")
    private Date timestamp;

    @Field("_version_")
    private Long version;

    @Field("genre_txt")
    private List<String> genre;

    @Field("plot_txt")
    private List<String> plot;

    @Field("actors_txt")
    private List<String> actors;

    @Field("summary_txt")
    private List<String> summary;

    @Field("author_s")
    private String author;

    @Field("score_i")
    private Integer score;

    @Field("date_dt")
    private Date date;

    @Field("sender_s")
    private String sender;

    @Field("source_s")
    private String source;

    @Field("text_txt")
    private List<String> text;
}




