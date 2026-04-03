package com.springbooteasyexcel.entity;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import com.alibaba.excel.annotation.format.NumberFormat;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import com.alibaba.excel.annotation.write.style.HeadFontStyle;
import com.alibaba.excel.annotation.write.style.HeadRowHeight;
import lombok.Builder;

import java.math.BigDecimal;
import java.util.Date;

/**
 * Excel DTO - JDK21 用 record 替代普通 POJO（EasyExcel 需要 @Builder 配合）
 * 注意：EasyExcel 读取时需要无参构造，所以导入用普通 class，导出可用 record
 */
@HeadRowHeight(25)
@HeadFontStyle(fontName = "微软雅黑", fontHeightInPoints = 12)
public class UserExcelDTO {

    @ExcelProperty(value = "用户ID", index = 0)
    @ColumnWidth(15)
    private Long id;

    @ExcelProperty(value = "用户名", index = 1)
    @ColumnWidth(20)
    private String username;

    @ExcelProperty(value = "邮箱", index = 2)
    @ColumnWidth(30)
    private String email;

    @ExcelProperty(value = "手机号", index = 3)
    @ColumnWidth(15)
    private String phone;

    @ExcelProperty(value = "年龄", index = 4)
    @ColumnWidth(10)
    private Integer age;

    @ExcelProperty(value = "余额", index = 5)
    @ColumnWidth(15)
    @NumberFormat("#,##0.00")
    private BigDecimal balance;

    @ExcelProperty(value = "注册时间", index = 6)
    @ColumnWidth(20)
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    @ExcelProperty(value = "状态", index = 7)
    @ColumnWidth(10)
    private String status;

    @ExcelIgnore
    private String password;

    public UserExcelDTO() {}

    @Builder
    public UserExcelDTO(Long id, String username, String email, String phone,
                        Integer age, BigDecimal balance, Date createTime, String status) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.phone = phone;
        this.age = age;
        this.balance = balance;
        this.createTime = createTime;
        this.status = status;
    }

    // Getters/Setters (EasyExcel 需要)
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public Integer getAge() { return age; }
    public void setAge(Integer age) { this.age = age; }
    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}