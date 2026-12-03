package com.gallery.gallerybackend.service.impl;

import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.common.ResultCode;
import com.gallery.gallerybackend.dto.WorkVO;
import com.gallery.gallerybackend.entity.Album;
import com.gallery.gallerybackend.entity.UserCollect;
import com.gallery.gallerybackend.entity.Work;
import com.gallery.gallerybackend.mapper.AlbumMapper;
import com.gallery.gallerybackend.mapper.UserCollectMapper;
import com.gallery.gallerybackend.mapper.WorkMapper;
import com.gallery.gallerybackend.security.SecurityUtils;
import com.gallery.gallerybackend.service.CollectService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 收藏业务实现：与点赞对称，插入记录与作品收藏数 +1 同事务
 */
@Service
public class CollectServiceImpl implements CollectService {

    private final UserCollectMapper userCollectMapper;

    private final WorkMapper workMapper;

    private final AlbumMapper albumMapper;

    public CollectServiceImpl(UserCollectMapper userCollectMapper, WorkMapper workMapper,
                              AlbumMapper albumMapper) {
        this.userCollectMapper = userCollectMapper;
        this.workMapper = workMapper;
        this.albumMapper = albumMapper;
    }

    @Override
    @Transactional
    public void collect(Long workId) {
        Work work = workMapper.selectById(workId);
        if (work == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "作品不存在");
        }
        Long userId = SecurityUtils.currentUserId();
        if (userCollectMapper.countByUserAndWork(userId, workId) > 0) {
            return;
        }
        UserCollect userCollect = new UserCollect();
        userCollect.setUserId(userId);
        userCollect.setWorkId(workId);
        try {
            userCollectMapper.insert(userCollect);
        } catch (DuplicateKeyException ex) {
            // 并发下唯一键冲突兜底，计数不再增加
            return;
        }
        workMapper.increaseCollectCount(workId);
    }

    @Override
    @Transactional
    public void uncollect(Long workId) {
        Long userId = SecurityUtils.currentUserId();
        int deleted = userCollectMapper.deleteByUserAndWork(userId, workId);
        if (deleted > 0) {
            workMapper.decreaseCollectCount(workId);
        }
    }

    @Override
    public List<WorkVO> myCollected() {
        Long userId = SecurityUtils.currentUserId();
        List<Work> works = workMapper.selectCollectedWorks(userId);
        if (works.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> ids = new ArrayList<>();
        for (Work work : works) {
            ids.add(work.getId());
        }
        Set<Long> likedIds = new HashSet<>(workMapper.selectLikedWorkIds(userId, ids));
        Map<Long, String> albumNames = new HashMap<>();
        for (Album album : albumMapper.selectAll()) {
            albumNames.put(album.getId(), album.getName());
        }
        List<WorkVO> list = new ArrayList<>();
        for (Work work : works) {
            WorkVO vo = toVO(work);
            vo.setLiked(likedIds.contains(work.getId()));
            vo.setCollected(Boolean.TRUE);
            if (work.getCollectionId() != null) {
                vo.setCollectionName(albumNames.get(work.getCollectionId()));
            }
            list.add(vo);
        }
        return list;
    }

    private WorkVO toVO(Work work) {
        WorkVO vo = new WorkVO();
        vo.setId(work.getId());
        vo.setCollectionId(work.getCollectionId());
        vo.setTitle(work.getTitle());
        vo.setContent(work.getContent());
        vo.setType(work.getType());
        vo.setCoverUrl(work.getCoverUrl());
        vo.setResourceUrl(work.getResourceUrl());
        vo.setLikeCount(work.getLikeCount());
        vo.setCollectCount(work.getCollectCount());
        vo.setCreateTime(work.getCreateTime());
        vo.setUpdateTime(work.getUpdateTime());
        return vo;
    }
}
