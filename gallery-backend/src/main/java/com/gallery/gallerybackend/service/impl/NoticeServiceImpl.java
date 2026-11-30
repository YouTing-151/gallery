package com.gallery.gallerybackend.service.impl;

import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.common.ResultCode;
import com.gallery.gallerybackend.dto.NoticeQuery;
import com.gallery.gallerybackend.dto.NoticeRequest;
import com.gallery.gallerybackend.dto.NoticeVO;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.entity.Notice;
import com.gallery.gallerybackend.mapper.NoticeMapper;
import com.gallery.gallerybackend.security.SecurityUtils;
import com.gallery.gallerybackend.service.NoticeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 站点通知实现
 */
@Service
public class NoticeServiceImpl implements NoticeService {

    private final NoticeMapper noticeMapper;

    public NoticeServiceImpl(NoticeMapper noticeMapper) {
        this.noticeMapper = noticeMapper;
    }

    @Override
    public PageResult<NoticeVO> page(NoticeQuery query) {
        List<Notice> notices = noticeMapper.selectPage(query.getKeyword(), query.getOffset(), query.getSize());
        int total = noticeMapper.countPage(query.getKeyword());
        List<NoticeVO> list = new ArrayList<>();
        for (Notice notice : notices) {
            list.add(toVO(notice));
        }
        return PageResult.of(list, total, query.getPage(), query.getSize());
    }

    @Override
    @Transactional
    public Long create(NoticeRequest request) {
        Notice notice = new Notice();
        notice.setTitle(request.getTitle());
        notice.setContent(request.getContent());
        notice.setAdminId(SecurityUtils.currentUserId());
        noticeMapper.insert(notice);
        return notice.getId();
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (noticeMapper.selectById(id) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "通知不存在");
        }
        noticeMapper.deleteById(id);
    }

    private NoticeVO toVO(Notice notice) {
        NoticeVO vo = new NoticeVO();
        vo.setId(notice.getId());
        vo.setTitle(notice.getTitle());
        vo.setContent(notice.getContent());
        vo.setCreateTime(notice.getCreateTime());
        return vo;
    }
}