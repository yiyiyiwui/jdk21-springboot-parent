package com.springbootmongodb.service;

import com.springbootmongodb.entity.Article;
import com.springbootmongodb.repository.ArticleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * MongoDB Service - JDK21 (使用 var + Stream API)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ArticleService {

    private final ArticleRepository articleRepository;
    private final MongoTemplate mongoTemplate;

    public Article save(Article article) {
        return articleRepository.save(article);
    }

    public Article findById(String id) {
        return articleRepository.findById(id).orElse(null);
    }

    public List<Article> findByAuthor(String author) {
        return articleRepository.findByAuthor(author);
    }

    public List<Article> findByTag(String tag) {
        return articleRepository.findByTagsContaining(tag);
    }

    public Page<Article> findPublished(int page, int size) {
        return articleRepository.findByPublished(true,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createTime")));
    }

    public List<Article> searchByTitle(String keyword) {
        return articleRepository.searchByTitle(keyword);
    }

    /** MongoTemplate 复杂条件查询 */
    public List<Article> complexQuery(String author, List<String> tags, Boolean published) {
        var criteria = new Criteria();
        if (author != null)                    criteria.and("author").is(author);
        if (tags != null && !tags.isEmpty())   criteria.and("tags").in(tags);
        if (published != null)                 criteria.and("published").is(published);

        var query = new Query(criteria)
                .with(Sort.by(Sort.Direction.DESC, "createTime"))
                .limit(20);
        return mongoTemplate.find(query, Article.class);
    }

    /** 原子自增浏览量 */
    public void incrementViewCount(String id) {
        mongoTemplate.updateFirst(
                new Query(Criteria.where("_id").is(id)),
                new Update().inc("viewCount", 1),
                Article.class);
    }

    /** 原子自增点赞数 */
    public void incrementLikeCount(String id) {
        mongoTemplate.updateFirst(
                new Query(Criteria.where("_id").is(id)),
                new Update().inc("likeCount", 1),
                Article.class);
    }

    public void delete(String id) {
        articleRepository.deleteById(id);
    }

    public long countPublished() {
        return articleRepository.countByPublished(true);
    }
}