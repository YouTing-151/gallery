package com.gallery.gallerybackend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 首页站点统计：粉丝数（注册访客数）、作品被点赞总数、被收藏总数
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StatsVO {

    private long fans;

    private long likeTotal;

    private long collectTotal;
}