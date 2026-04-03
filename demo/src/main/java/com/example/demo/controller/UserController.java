package com.example.demo.controller;

import com.example.demo.pojo.User;
import com.example.demo.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 图表数据测试
 */
@RestController
@RequestMapping("/users")
@Slf4j
public class UserController {

    @Autowired
    private UserService userService;

    // GET /api/users - 查询所有
    @GetMapping
    public List<User> getAll() {
        List<User> allUsers = userService.getAllUsers();
        log.info("查询全部：{}",allUsers.toString());
        return allUsers;
    }

    // GET /api/users/1 - 查询单个
    @GetMapping("/{id}")
    public User getById(@PathVariable Long id) {
        log.info("查询单个:{}",id.toString());
        return userService.getUserById(id);
    }

    // POST /api/users - 新增
    @PostMapping
    public User create(@RequestBody User user) {
        log.info("新增:{}",user.toString());
        return userService.createUser(user);
    }

    // PUT /api/users - 修改
    @PutMapping
    public User update(@RequestBody User user) {
        log.info("修改：{}",user.toString());
        User updateUser = userService.updateUser(user);
        log.info("修改后返回：{}",updateUser.toString());
        return updateUser;
    }

    // DELETE /api/users/1 - 删除
    @DeleteMapping("/{id}")
    public String delete(@PathVariable Long id) {
        log.info("删除：{}",id.toString());
        userService.deleteUser(id);
        return "Deleted";
    }

}