package com.gallery.gallerybackend.service.impl;

import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.common.ResultCode;
import com.gallery.gallerybackend.dto.CollectionRequest;
import com.gallery.gallerybackend.dto.CollectionVO;
import com.gallery.gallerybackend.entity.Album;
import com.gallery.gallerybackend.mapper.AlbumMapper;
import com.gallery.gallerybackend.service.AlbumService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 合集业务实现：父合集校验、防环、树形组装、删除占用校验
 */
@Service
public class AlbumServiceImpl implements AlbumService {

    /** 向上追溯父链的最大深度，防止脏数据成环导致死循环 */
    private static final int MAX_DEPTH = 1000;

    private final AlbumMapper albumMapper;

    public AlbumServiceImpl(AlbumMapper albumMapper) {
        this.albumMapper = albumMapper;
    }

    @Override
    public List<CollectionVO> tree() {
        List<Album> all = albumMapper.selectAll();
        Map<Long, CollectionVO> map = new HashMap<>();
        for (Album album : all) {
            map.put(album.getId(), toVO(album));
        }
        List<CollectionVO> roots = new ArrayList<>();
        for (Album album : all) {
            CollectionVO vo = map.get(album.getId());
            Long parentId = album.getParentId() == null ? 0L : album.getParentId();
            if (parentId == 0L) {
                roots.add(vo);
                continue;
            }
            CollectionVO parent = map.get(parentId);
            if (parent != null) {
                parent.getChildren().add(vo);
            } else {
                // 父合集被删但子记录还在时，降级为一级，避免数据静默丢失
                roots.add(vo);
            }
        }
        return roots;
    }

    @Override
    public List<CollectionVO> list() {
        List<Album> all = albumMapper.selectAll();
        List<CollectionVO> list = new ArrayList<>();
        for (Album album : all) {
            list.add(toVO(album));
        }
        return list;
    }

    @Override
    @Transactional
    public Long create(CollectionRequest request) {
        Long parentId = request.getParentId() == null ? 0L : request.getParentId();
        validateParentExists(parentId);
        Album album = new Album();
        album.setName(request.getName().trim());
        album.setParentId(parentId);
        album.setSort(request.getSort() == null ? 0 : request.getSort());
        albumMapper.insert(album);
        return album.getId();
    }

    @Override
    @Transactional
    public void update(Long id, CollectionRequest request) {
        Album album = getExisting(id);
        Long parentId = request.getParentId() == null ? 0L : request.getParentId();
        if (parentId != 0L) {
            if (parentId.equals(id)) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "父合集不能是自己");
            }
            validateParentExists(parentId);
            validateNoCycle(id, parentId);
        }
        album.setName(request.getName().trim());
        album.setParentId(parentId);
        album.setSort(request.getSort() == null ? album.getSort() : request.getSort());
        albumMapper.update(album);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        getExisting(id);
        if (albumMapper.countChildren(id) > 0) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "请先删除子合集");
        }
        if (albumMapper.countWorks(id) > 0) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "请先删除作品");
        }
        albumMapper.deleteById(id);
    }

    /** 父合集必须存在（parentId=0 表示一级，无需校验） */
    private void validateParentExists(Long parentId) {
        if (parentId == null || parentId == 0L) {
            return;
        }
        if (albumMapper.selectById(parentId) == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "父合集不存在");
        }
    }

    /** 防止把自身子孙设为父合集：沿新父节点向上追溯，遇到自身即拒绝 */
    private void validateNoCycle(Long selfId, Long parentId) {
        Long cursor = parentId;
        int depth = 0;
        while (cursor != null && cursor != 0L) {
            if (cursor.equals(selfId)) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "不能把子合集设为自己的父合集");
            }
            if (++depth > MAX_DEPTH) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "合集层级异常，请联系管理员");
            }
            Album parent = albumMapper.selectById(cursor);
            if (parent == null) {
                return;
            }
            cursor = parent.getParentId();
        }
    }

    private Album getExisting(Long id) {
        Album album = albumMapper.selectById(id);
        if (album == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "合集不存在");
        }
        return album;
    }

    private CollectionVO toVO(Album album) {
        CollectionVO vo = new CollectionVO();
        vo.setId(album.getId());
        vo.setName(album.getName());
        vo.setParentId(album.getParentId());
        vo.setSort(album.getSort());
        vo.setCreateTime(album.getCreateTime());
        vo.setUpdateTime(album.getUpdateTime());
        return vo;
    }
}
