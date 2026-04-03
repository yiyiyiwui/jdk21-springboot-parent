package com.springbootmongodb.repository;

import com.springbootmongodb.entity.Article;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.List;

public interface ArticleRepository extends MongoRepository<Article, String> {

    List<Article> findByAuthor(String author);

    List<Article> findByTagsContaining(String tag);

    Page<Article> findByPublished(Boolean published, Pageable pageable);

    @Query("{ 'title': { $regex: ?0, $options: 'i' } }")
    List<Article> searchByTitle(String keyword);

    long countByPublished(Boolean published);
}