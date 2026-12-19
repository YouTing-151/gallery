package com.gallery.gallerybackend.service.impl;

import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.common.ResultCode;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.dto.WorkQuery;
import com.gallery.gallerybackend.dto.WorkRequest;
import com.gallery.gallerybackend.dto.WorkVO;
import com.gallery.gallerybackend.entity.Album;
import com.gallery.gallerybackend.entity.Work;
import com.gallery.gallerybackend.mapper.AlbumMapper;
import com.gallery.gallerybackend.mapper.WorkMapper;
import com.gallery.gallerybackend.security.SecurityUtils;
import com.gallery.gallerybackend.service.WorkService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 作品业务实现：分页筛选、类型校验、合集归属校验、点赞收藏状态回填
 */
@Service
public class WorkServiceImpl implements WorkService {

    private static final Set<String> ALLOWED_TYPES = Set.of("image", "video", "audio");

    private final WorkMapper workMapper;

    private final AlbumMapper albumMapper;

    public WorkServiceImpl(WorkMapper workMapper, AlbumMapper albumMapper) {
        this.workMapper = workMapper;
        this.albumMapper = albumMapper;
    }

    @Override
    public PageResult<WorkVO> page(WorkQuery query) {
        List<Work> works = workMapper.selectPage(query.getKeyword(), query.getCollectionId(),
                query.getType(), query.getOffset(), query.getSize());
        int total = workMapper.countPage(query.getKeyword(), query.getCollectionId(), query.getType());
        if (works.isEmpty()) {
            return PageResult.of(new ArrayList<>(), total, query.getPage(), query.getSize());
        }

        // 一次 IN 查询取回当前用户对本页作品的点赞 / 收藏状态，避免 N+1
        List<Long> ids = new ArrayList<>();
        for (Work work : works) {
            ids.add(work.getId());
        }
        // 游客未登录时没有点赞/收藏记录，直接按全 false 处理
        Long userId = SecurityUtils.currentUserIdOrNull();
        Set<Long> likedIds = userId == null ? new HashSet<>()
                : new HashSet<>(workMapper.selectLikedWorkIds(userId, ids));
        Set<Long> collectedIds = userId == null ? new HashSet<>()
                : new HashSet<>(workMapper.selectCollectedWorkIds(userId, ids));

        Map<Long, String> albumNames = albumNameMap();
        List<WorkVO> list = new ArrayList<>();
        for (Work work : works) {
            WorkVO vo = toVO(work);
            vo.setLiked(likedIds.contains(work.getId()));
            vo.setCollected(collectedIds.contains(work.getId()));
            if (work.getCollectionId() != null) {
                vo.setCollectionName(albumNames.get(work.getCollectionId()));
            }
            list.add(vo);
        }
        return PageResult.of(list, total, query.getPage(), query.getSize());
    }

    @Override
    public WorkVO detail(Long id) {
        Work work = getExisting(id);
        WorkVO vo = toVO(work);
        Long userId = SecurityUtils.currentUserIdOrNull();
        if (userId != null) {
            vo.setLiked(workMapper.countLike(userId, id) > 0);
            vo.setCollected(workMapper.countCollect(userId, id) > 0);
        } else {
            vo.setLiked(false);
            vo.setCollected(false);
        }
        if (work.getCollectionId() != null) {
            Album album = albumMapper.selectById(work.getCollectionId());
            if (album != null) {
                vo.setCollectionName(album.getName());
            }
        }
        return vo;
    }

    @Override
    @Transactional
    public Long create(WorkRequest request) {
        validateType(request.getType());
        validateCollection(request.getCollectionId());
        Work work = new Work();
        work.setCollectionId(request.getCollectionId());
        work.setTitle(request.getTitle().trim());
        work.setContent(request.getContent());
        work.setType(request.getType());
        work.setCoverUrl(request.getCoverUrl());
        work.setResourceUrl(request.getResourceUrl());
        // 计数只能由点赞 / 收藏模块维护，新增时固定为 0
        work.setLikeCount(0);
        work.setCollectCount(0);
        workMapper.insert(work);
        return work.getId();
    }

    @Override
    @Transactional
    public void update(Long id, WorkRequest request) {
        Work work = getExisting(id);
        validateType(request.getType());
        validateCollection(request.getCollectionId());
        work.setCollectionId(request.getCollectionId());
        work.setTitle(request.getTitle().trim());
        work.setContent(request.getContent());
        work.setType(request.getType());
        work.setCoverUrl(request.getCoverUrl());
        work.setResourceUrl(request.getResourceUrl());
        workMapper.update(work);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        getExisting(id);
        workMapper.deleteById(id);
    }

    /** 类型只允许 image / video / audio */
    private void validateType(String type) {
        if (type == null || !ALLOWED_TYPES.contains(type)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "作品类型只能是 image、video 或 audio");
        }
    }

    /** 归属合集必须存在（为空表示未归类） */
    private void validateCollection(Long collectionId) {
        if (collectionId == null || collectionId == 0L) {
            return;
        }
        if (albumMapper.selectById(collectionId) == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "所属合集不存在");
        }
    }

    private Work getExisting(Long id) {
        Work work = workMapper.selectById(id);
        if (work == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "作品不存在");
        }
        return work;
    }

    private Map<Long, String> albumNameMap() {
        Map<Long, String> map = new HashMap<>();
        for (Album album : albumMapper.selectAll()) {
            map.put(album.getId(), album.getName());
        }
        return map;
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
