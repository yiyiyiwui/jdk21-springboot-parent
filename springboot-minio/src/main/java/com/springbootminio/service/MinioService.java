package com.springbootminio.service;

import com.springbootminio.config.MinioConfig;
import io.minio.*;
import io.minio.http.Method;
import io.minio.messages.Bucket;
import io.minio.messages.Item;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * MinIO Service - JDK21 (使用 var 推断 + 文本块日志)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MinioService {

    private final MinioClient minioClient;
    private final MinioConfig minioConfig;

    public void createBucketIfNotExists(String bucketName) throws Exception {
        var exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build());
        if (!exists) {
            minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
            log.info("Bucket 创建成功: {}", bucketName);
        }
    }

    public String uploadFile(MultipartFile file) throws Exception {
        return uploadFile(file, minioConfig.getBucketName());
    }

    public String uploadFile(MultipartFile file, String bucketName) throws Exception {
        createBucketIfNotExists(bucketName);

        var originalFilename = file.getOriginalFilename();
        var ext = (originalFilename != null && originalFilename.contains("."))
                ? originalFilename.substring(originalFilename.lastIndexOf("."))
                : "";
        var objectName = "uploads/" + UUID.randomUUID() + ext;

        minioClient.putObject(PutObjectArgs.builder()
                .bucket(bucketName)
                .object(objectName)
                .stream(file.getInputStream(), file.getSize(), -1)
                .contentType(file.getContentType())
                .build());

        log.info("""
                文件上传成功:
                  bucket = {}
                  object = {}
                  size   = {} bytes
                """, bucketName, objectName, file.getSize());
        return objectName;
    }

    public String getPresignedUrl(String objectName, int expireSeconds) throws Exception {
        return minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                .bucket(minioConfig.getBucketName())
                .object(objectName)
                .method(Method.GET)
                .expiry(expireSeconds, TimeUnit.SECONDS)
                .build());
    }

    public InputStream downloadFile(String objectName) throws Exception {
        return minioClient.getObject(GetObjectArgs.builder()
                .bucket(minioConfig.getBucketName())
                .object(objectName)
                .build());
    }

    public void deleteFile(String objectName) throws Exception {
        minioClient.removeObject(RemoveObjectArgs.builder()
                .bucket(minioConfig.getBucketName())
                .object(objectName)
                .build());
        log.info("文件删除成功: {}", objectName);
    }

    public boolean fileExists(String objectName) {
        try {
            minioClient.statObject(StatObjectArgs.builder()
                    .bucket(minioConfig.getBucketName())
                    .object(objectName)
                    .build());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public List<String> listFiles(String prefix) throws Exception {
        var files = new ArrayList<String>();
        var results = minioClient.listObjects(ListObjectsArgs.builder()
                .bucket(minioConfig.getBucketName())
                .prefix(prefix)
                .recursive(true)
                .build());
        for (Result<Item> result : results) {
            files.add(result.get().objectName());
        }
        return files;
    }

    public List<String> listBuckets() throws Exception {
        return minioClient.listBuckets().stream().map(Bucket::name).toList(); // JDK16+ toList()
    }
}