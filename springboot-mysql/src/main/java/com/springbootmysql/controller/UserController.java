package com.springbootmysql.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.springbootcommon.util.Result;
import com.springbootmysql.entity.User;
import com.springbootmysql.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

/**
 * 用户管理 Controller - JDK21 (使用 var 局部变量推断)
 */
@Tag(name = "MyBatis-Plus 用户管理")
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "创建用户")
    @PostMapping
    public Result<User> create(@RequestBody User user) {
        return Result.success(userService.createUser(user));
    }

    @Operation(summary = "根据ID查询")
    @GetMapping("/{id}")
    public Result<User> getById(@PathVariable Long id) {
        var user = userService.getById(id);
        if (user == null) {
            return Result.error(404, "用户不存在");
        }
        return Result.success(user);
    }

    @Operation(summary = "分页查询（内置）")
    @GetMapping("/page")
    public Result<IPage<User>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) Integer status) {
        return Result.success(userService.pageUsers(pageNum, pageSize, username, status));
    }

    @Operation(summary = "按年龄范围查询")
    @GetMapping("/age-range")
    public Result<List<User>> getByAgeRange(@RequestParam int minAge, @RequestParam int maxAge) {
        return Result.success(userService.getUsersByAgeRange(minAge, maxAge));
    }

    @Operation(summary = "更新状态")
    @PutMapping("/{id}/status")
    public Result<String> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        userService.updateStatus(id, status);
        return Result.success("更新成功");
    }

    @Operation(summary = "更新用户")
    @PutMapping
    public Result<String> update(@RequestBody User user) {
        userService.updateById(user);
        return Result.success("更新成功");
    }

    @Operation(summary = "逻辑删除")
    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        userService.removeById(id);
        return Result.success("删除成功");
    }

    @Operation(summary = "批量创建（演示）")
    @PostMapping("/batch")
    public Result<String> batchCreate(@RequestParam(defaultValue = "10") int count) {
        var users = new ArrayList<User>(count);
        for (int i = 1; i <= count; i++) {
            // JDK21: @Builder 链式构建更清晰
            users.add(User.builder()
                    .username("jdk21User" + System.currentTimeMillis() + i)
                    .password("password123")
                    .email("jdk21_" + i + "@example.com")
                    .age(20 + i % 30)
                    .status(1)
                    .version(0)
                    .build());
        }
        userService.batchCreate(users);
        return Result.success("批量创建 " + count + " 个用户成功");
    }
}