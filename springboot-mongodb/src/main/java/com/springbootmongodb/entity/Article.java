package com.springbootmongodb.entity;

import lombok.Builder;
import lombok.Data;
import lombok.With;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * MongoDB 文档实体 - JDK21 @With 支持不可变更新
 */
@Data
@Builder
@With
@Document(collection = "articles")
public class Article {

    @Id
    private String id;

    @Indexed
    private String title;

    private String content;
    private String author;

    @Indexed
    private List<String> tags;

    private Map<String, Object> metadata;

    @Builder.Default
    private Integer viewCount = 0;

    @Builder.Default
    private Integer likeCount = 0;

    private Boolean published;

    @CreatedDate
    private LocalDateTime createTime;

    @LastModifiedDate
    private LocalDateTime updateTime;
}