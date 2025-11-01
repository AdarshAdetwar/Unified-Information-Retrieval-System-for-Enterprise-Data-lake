package com.example.aggregator.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.*;

@Configuration
public class WordMappingConfig {
    @Bean
    public Map<String, List<String>> synonymMap() {
        Map<String, List<String>> map = new HashMap<>();
        map.put("java", Arrays.asList("java", "jdk", "jvm", "spring"));
        map.put("laptop", Arrays.asList("laptop", "notebook", "ultrabook"));
        map.put("revenue", Arrays.asList("revenue", "sales", "income"));
        map.put("ai", Arrays.asList("ai", "artificial intelligence", "ml", "machine learning"));
        map.put("crypto", Arrays.asList("crypto", "bitcoin", "btc", "ethereum"));
        return map;
    }
}
