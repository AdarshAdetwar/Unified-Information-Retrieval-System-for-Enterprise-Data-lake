package com.example.sql.repositories;

import com.example.sql.entities.W3school;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface W3schoolRepository extends JpaRepository<W3school, Integer> {

    @Query("SELECT w FROM W3school w WHERE " +
           "LOWER(w.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(w.description) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +   // ✅ Fix: include description
           "LOWER(w.link) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    List<W3school> searchInAllFields(@Param("keyword") String keyword);
}
