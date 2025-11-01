package com.example.sql.repositories;

import com.example.sql.entities.MyntraProduct;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MyntraProductRepository extends JpaRepository<MyntraProduct, Integer> {

    @Query("SELECT m FROM MyntraProduct m WHERE " +
           "LOWER(m.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(m.description) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(m.link) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    List<MyntraProduct> searchInAllFields(@Param("keyword") String keyword);
}
