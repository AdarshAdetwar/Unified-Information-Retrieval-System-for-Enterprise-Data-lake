package com.example.sql.entities;

import java.time.LocalDateTime;

import javax.persistence.*;

//import jakarta.persistence.*;

@Entity
@Table(name = "snapdeal_products")
public class SnapdealProduct {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    private String title;
    private String price;
    private String link;
    private LocalDateTime scraped_at;

    @Column(columnDefinition = "TEXT")   // ✅ Fix: allow long product descriptions
    private String description;

    // Getters and Setters
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getPrice() { return price; }
    public void setPrice(String price) { this.price = price; }

    public String getLink() { return link; }
    public void setLink(String link) { this.link = link; }

    public LocalDateTime getScraped_at() { return scraped_at; }
    public void setScraped_at(LocalDateTime scraped_at) { this.scraped_at = scraped_at; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
