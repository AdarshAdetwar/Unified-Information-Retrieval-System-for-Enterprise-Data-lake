package com.example.sql.repositories;

import com.example.sql.entities.StackOverflow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface StackOverflowQuestionRepository extends JpaRepository<StackOverflow, Integer> {

    @Query("SELECT s FROM StackOverflow s WHERE " +
           "LOWER(s.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(s.description) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(s.link) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    List<StackOverflow> searchInAllFields(@Param("keyword") String keyword);
}
