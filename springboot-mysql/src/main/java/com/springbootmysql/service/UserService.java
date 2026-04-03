package com.springbootmysql.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.springbootcommon.util.BusinessException;
import com.springbootmysql.entity.User;
import com.springbootmysql.mapper.UserMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 用户 Service - JDK21
 */
@Slf4j
@Service
public class UserService extends ServiceImpl<UserMapper, User> {

    @Transactional(rollbackFor = Exception.class)
    public User createUser(User user) {
        long count = lambdaQuery().eq(User::getUsername, user.getUsername()).count();
        if (count > 0) {
            throw BusinessException.conflict("用户名已存在: " + user.getUsername());
        }
        user.setStatus(1);
        user.setVersion(0);
        save(user);
        return user;
    }

    public IPage<User> pageUsers(int pageNum, int pageSize, String username, Integer status) {
        var wrapper = new LambdaQueryWrapper<User>()
                .like(StringUtils.hasText(username), User::getUsername, username)
                .eq(status != null, User::getStatus, status)
                .orderByDesc(User::getCreateTime);
        return page(new Page<>(pageNum, pageSize), wrapper);
    }

    public IPage<User> pageUsersCustom(int pageNum, int pageSize, String username) {
        return baseMapper.selectUserPage(new Page<>(pageNum, pageSize), username);
    }

    public List<User> getUsersByAgeRange(int minAge, int maxAge) {
        return baseMapper.selectByAgeRange(minAge, maxAge);
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean updateStatus(Long userId, Integer status) {
        return update(new LambdaUpdateWrapper<User>()
                .eq(User::getId, userId)
                .set(User::getStatus, status));
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean batchCreate(List<User> users) {
        return saveBatch(users, 100);
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean updateWithOptimisticLock(User user) {
        return updateById(user);
    }

    public long countByStatus(Integer status) {
        return lambdaQuery().eq(User::getStatus, status).count();
    }
}