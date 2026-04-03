package com.springbooteasyexcel.service;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.write.style.column.LongestMatchColumnWidthStyleStrategy;
import com.springbooteasyexcel.entity.UserExcelDTO;
import com.springbooteasyexcel.listener.UserExcelListener;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * EasyExcel Service - JDK21 (jakarta.servlet 替代 javax.servlet)
 */
@Slf4j
@Service
public class EasyExcelService {

    public void exportUsers(HttpServletResponse response, String filename) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setHeader("Content-Disposition", "attachment;filename*=utf-8''" + encoded + ".xlsx");

        EasyExcel.write(response.getOutputStream(), UserExcelDTO.class)
                .registerWriteHandler(new LongestMatchColumnWidthStyleStrategy())
                .sheet("用户列表")
                .doWrite(buildMockData(100));
    }

    public void exportUsersMultiSheet(HttpServletResponse response) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        response.setHeader("Content-Disposition", "attachment;filename*=utf-8''multi_sheet.xlsx");

        // JDK21: try-with-resources
        try (var excelWriter = EasyExcel.write(response.getOutputStream(), UserExcelDTO.class).build()) {
            excelWriter.write(buildMockData(50), EasyExcel.writerSheet(0, "第一页").build());
            excelWriter.write(buildMockData(50), EasyExcel.writerSheet(1, "第二页").build());
        }
    }

    public Map<String, Object> importUsers(MultipartFile file) throws IOException {
        var listener = new UserExcelListener();
        EasyExcel.read(file.getInputStream(), UserExcelDTO.class, listener).sheet().doRead();
        // JDK21: Map.of() 不可变Map
        return Map.of(
                "total", listener.getTotalCount(),
                "success", listener.getSuccessCount(),
                "errors", listener.getErrorMessages()
        );
    }

    public void downloadTemplate(HttpServletResponse response) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        response.setHeader("Content-Disposition", "attachment;filename*=utf-8''user_import_template.xlsx");

        var demo = UserExcelDTO.builder()
                .username("示例用户名")
                .email("demo@example.com")
                .phone("13800138000")
                .age(25)
                .build();

        EasyExcel.write(response.getOutputStream(), UserExcelDTO.class)
                .sheet("导入模板")
                .doWrite(List.of(demo));
    }

    private List<UserExcelDTO> buildMockData(int count) {
        var list = new ArrayList<UserExcelDTO>(count);
        for (int i = 1; i <= count; i++) {
            list.add(UserExcelDTO.builder()
                    .id((long) i)
                    .username("JDK21用户" + i)
                    .email("jdk21_" + i + "@example.com")
                    .phone("138" + "%08d".formatted(i))
                    .age(20 + i % 40)
                    .balance(new BigDecimal(i * 100))
                    .createTime(new Date())
                    .status(i % 3 == 0 ? "禁用" : "正常")
                    .build());
        }
        return list;
    }
}