package com.springbooteasyexcel.controller;

import com.springbootcommon.util.Result;
import com.springbooteasyexcel.service.EasyExcelService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

/**
 * EasyExcel Controller - JDK21 (jakarta.servlet)
 */
@Tag(name = "EasyExcel 导入导出")
@RestController
@RequestMapping("/excel")
@RequiredArgsConstructor
public class EasyExcelController {

    private final EasyExcelService easyExcelService;

    @Operation(summary = "导出用户列表")
    @GetMapping("/export/users")
    public void exportUsers(HttpServletResponse response) throws IOException {
        easyExcelService.exportUsers(response, "用户列表");
    }

    @Operation(summary = "多Sheet导出")
    @GetMapping("/export/multi-sheet")
    public void exportMultiSheet(HttpServletResponse response) throws IOException {
        easyExcelService.exportUsersMultiSheet(response);
    }

    @Operation(summary = "下载导入模板")
    @GetMapping("/template")
    public void downloadTemplate(HttpServletResponse response) throws IOException {
        easyExcelService.downloadTemplate(response);
    }

    @Operation(summary = "导入用户数据")
    @PostMapping("/import/users")
    public Result<Map<String, Object>> importUsers(@RequestParam("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) return Result.error("文件不能为空");
        String name = file.getOriginalFilename();
        if (name == null || (!name.endsWith(".xlsx") && !name.endsWith(".xls"))) {
            return Result.error("只支持 .xlsx / .xls 格式");
        }
        return Result.success(easyExcelService.importUsers(file));
    }
}