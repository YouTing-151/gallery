package com.gallery.gallerybackend.controller;

import com.gallery.gallerybackend.common.Result;
import com.gallery.gallerybackend.dto.StatsVO;
import com.gallery.gallerybackend.mapper.UserMapper;
import com.gallery.gallerybackend.mapper.WorkMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 站点公开统计接口：首页展示粉丝数、被点赞数、被收藏数（游客可访问）
 */
@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final UserMapper userMapper;

    private final WorkMapper workMapper;

    public StatsController(UserMapper userMapper, WorkMapper workMapper) {
        this.userMapper = userMapper;
        this.workMapper = workMapper;
    }

    @GetMapping
    public Result<StatsVO> overview() {
        StatsVO vo = new StatsVO(
                userMapper.countByRole("user"),
                workMapper.sumLikeCount(),
                workMapper.sumCollectCount());
        return Result.success(vo);
    }
}