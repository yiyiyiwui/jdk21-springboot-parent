package com.springbooteasyexcel.listener;

import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.event.AnalysisEventListener;
import com.springbooteasyexcel.entity.UserExcelDTO;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;

/**
 * Excel 读取监听器 - JDK21 版
 */
@Slf4j
public class UserExcelListener extends AnalysisEventListener<UserExcelDTO> {

    private static final int BATCH_SIZE = 200;

    @Getter private final List<UserExcelDTO> dataList = new ArrayList<>();
    @Getter private int totalCount = 0;
    @Getter private int successCount = 0;
    @Getter private final List<String> errorMessages = new ArrayList<>();

    @Override
    public void invoke(UserExcelDTO data, AnalysisContext context) {
        // JDK21: 使用 if-null 模式
        if (data.getUsername() == null || data.getUsername().isBlank()) {
            int rowIndex = context.readRowHolder().getRowIndex();
            errorMessages.add("第 %d 行：用户名不能为空".formatted(rowIndex));
            return;
        }
        dataList.add(data);
        totalCount++;
        if (dataList.size() >= BATCH_SIZE) {
            saveData();
            dataList.clear();
        }
    }

    @Override
    public void doAfterAllAnalysed(AnalysisContext context) {
        if (!dataList.isEmpty()) {
            saveData();
        }
        log.info("Excel解析完成：总计 {} 条，成功 {} 条，失败 {} 条",
                totalCount, successCount, errorMessages.size());
    }

    private void saveData() {
        log.info("批量保存 {} 条", dataList.size());
        // userService.batchSave(dataList);
        successCount += dataList.size();
    }
}