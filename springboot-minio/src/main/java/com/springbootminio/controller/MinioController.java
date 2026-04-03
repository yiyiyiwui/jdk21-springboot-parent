package com.springbootminio.controller;

import com.springbootcommon.util.Result;
import com.springbootminio.service.MinioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * MinIO Controller - JDK21
 */
@Tag(name = "MinIO 文件管理")
@RestController
@RequestMapping("/minio")
@RequiredArgsConstructor
public class MinioController {

    private final MinioService minioService;

    @Operation(summary = "上传文件")
    @PostMapping("/upload")
    public Result<Map<String, String>> upload(@RequestParam("file") MultipartFile file) throws Exception {
        var objectName = minioService.uploadFile(file);
        var url = minioService.getPresignedUrl(objectName, 3600);
        return Result.success(Map.of("objectName", objectName, "url", url));
    }

    @Operation(summary = "获取预签名URL")
    @GetMapping("/presigned-url")
    public Result<String> getPresignedUrl(@RequestParam String objectName,
                                          @RequestParam(defaultValue = "3600") int expireSeconds) throws Exception {
        return Result.success(minioService.getPresignedUrl(objectName, expireSeconds));
    }

    @Operation(summary = "下载文件")
    @GetMapping("/download")
    public ResponseEntity<byte[]> download(@RequestParam String objectName) throws Exception {
        var inputStream = minioService.downloadFile(objectName);
        var bytes = inputStream.readAllBytes();
        var filename = objectName.contains("/")
                ? objectName.substring(objectName.lastIndexOf("/") + 1)
                : objectName;
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment;filename=" + filename)
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(bytes);
    }

    @Operation(summary = "删除文件")
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam String objectName) throws Exception {
        minioService.deleteFile(objectName);
        return Result.success("删除成功");
    }

    @Operation(summary = "列出文件")
    @GetMapping("/list")
    public Result<List<String>> listFiles(@RequestParam(defaultValue = "") String prefix) throws Exception {
        return Result.success(minioService.listFiles(prefix));
    }

    @Operation(summary = "列出所有Bucket")
    @GetMapping("/buckets")
    public Result<List<String>> listBuckets() throws Exception {
        return Result.success(minioService.listBuckets());
    }

    @Operation(summary = "文件是否存在")
    @GetMapping("/exists")
    public Result<Boolean> exists(@RequestParam String objectName) {
        return Result.success(minioService.fileExists(objectName));
    }
}