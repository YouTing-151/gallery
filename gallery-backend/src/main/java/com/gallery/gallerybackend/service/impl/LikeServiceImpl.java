package com.gallery.gallerybackend.service.impl;

import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.common.ResultCode;
import com.gallery.gallerybackend.entity.UserLike;
import com.gallery.gallerybackend.entity.Work;
import com.gallery.gallerybackend.mapper.UserLikeMapper;
import com.gallery.gallerybackend.mapper.WorkMapper;
import com.gallery.gallerybackend.security.SecurityUtils;
import com.gallery.gallerybackend.service.LikeService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 点赞业务实现：插入点赞记录与作品点赞数 +1 必须同事务
 */
@Service
public class LikeServiceImpl implements LikeService {

    private final UserLikeMapper userLikeMapper;

    private final WorkMapper workMapper;

    public LikeServiceImpl(UserLikeMapper userLikeMapper, WorkMapper workMapper) {
        this.userLikeMapper = userLikeMapper;
        this.workMapper = workMapper;
    }

    @Override
    @Transactional
    public void like(Long workId) {
        Work work = workMapper.selectById(workId);
        if (work == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "作品不存在");
        }
        Long userId = SecurityUtils.currentUserId();
        // 已点过赞直接返回，保证重复点赞不再加计数
        if (userLikeMapper.countByUserAndWork(userId, workId) > 0) {
            return;
        }
        UserLike userLike = new UserLike();
        userLike.setUserId(userId);
        userLike.setWorkId(workId);
        try {
            userLikeMapper.insert(userLike);
        } catch (DuplicateKeyException ex) {
            // 并发下两个请求同时通过上面的判断，唯一键兜底，计数不再增加
            return;
        }
        workMapper.increaseLikeCount(workId);
    }

    @Override
    @Transactional
    public void unlike(Long workId) {
        Long userId = SecurityUtils.currentUserId();
        int deleted = userLikeMapper.deleteByUserAndWork(userId, workId);
        // 确实删掉记录才减计数，未点赞时调用是幂等的
        if (deleted > 0) {
            workMapper.decreaseLikeCount(workId);
        }
    }
}
