package com.springbootmongodb.controller;

import com.springbootcommon.util.Result;
import com.springbootmongodb.entity.Article;
import com.springbootmongodb.service.ArticleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/**
 * MongoDB Controller - JDK21 (Stream + IntStream 生成测试数据)
 */
@Tag(name = "MongoDB 文章管理")
@RestController
@RequestMapping("/article")
@RequiredArgsConstructor
public class ArticleController {

    private final ArticleService articleService;

    @Operation(summary = "创建文章")
    @PostMapping
    public Result<Article> create(@RequestBody Article article) {
        return Result.success(articleService.save(article));
    }

    @Operation(summary = "根据ID查询")
    @GetMapping("/{id}")
    public Result<Article> getById(@PathVariable String id) {
        return Result.success(articleService.findById(id));
    }

    @Operation(summary = "按作者查询")
    @GetMapping("/author/{author}")
    public Result<List<Article>> getByAuthor(@PathVariable String author) {
        return Result.success(articleService.findByAuthor(author));
    }

    @Operation(summary = "按标签查询")
    @GetMapping("/tag/{tag}")
    public Result<List<Article>> getByTag(@PathVariable String tag) {
        return Result.success(articleService.findByTag(tag));
    }

    @Operation(summary = "分页查询已发布")
    @GetMapping("/published")
    public Result<Page<Article>> getPublished(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.success(articleService.findPublished(page, size));
    }

    @Operation(summary = "关键词搜索")
    @GetMapping("/search")
    public Result<List<Article>> search(@RequestParam String keyword) {
        return Result.success(articleService.searchByTitle(keyword));
    }

    @Operation(summary = "增加浏览量")
    @PostMapping("/{id}/view")
    public Result<String> view(@PathVariable String id) {
        articleService.incrementViewCount(id);
        return Result.success("浏览量+1");
    }

    @Operation(summary = "点赞")
    @PostMapping("/{id}/like")
    public Result<String> like(@PathVariable String id) {
        articleService.incrementLikeCount(id);
        return Result.success("点赞成功");
    }

    @Operation(summary = "删除文章")
    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable String id) {
        articleService.delete(id);
        return Result.success("删除成功");
    }

    @Operation(summary = "创建测试数据（JDK21 Stream版）")
    @PostMapping("/mock")
    public Result<String> createMock() {
        var tagPool = Arrays.asList("Java21", "VirtualThread", "Records", "SealedClass", "PatternMatching", "Kafka");
        // JDK21: IntStream.rangeClosed 替代 for 循环
        IntStream.rangeClosed(1, 10).forEach(i ->
                articleService.save(Article.builder()
                        .title("JDK21 文章 #" + i)
                        .content("这是第 %d 篇关于Java21新特性的文章。".formatted(i))
                        .author("作者" + (i % 3 + 1))
                        .tags(tagPool.subList(0, i % tagPool.size() + 1))
                        .published(i % 2 == 0)
                        .metadata(Map.of("source", "mock", "jdk", "21"))
                        .build())
        );
        return Result.success("创建了10篇JDK21测试文章");
    }
}