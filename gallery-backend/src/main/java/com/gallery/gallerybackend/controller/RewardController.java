package com.gallery.gallerybackend.controller;

import com.gallery.gallerybackend.common.Result;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.dto.RewardQuery;
import com.gallery.gallerybackend.dto.RewardRequest;
import com.gallery.gallerybackend.dto.RewardVO;
import com.gallery.gallerybackend.service.RewardService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

/**
 * 打赏接口
 */
@RestController
@RequestMapping("/api/rewards")
public class RewardController {

    private final RewardService rewardService;

    public RewardController(RewardService rewardService) {
        this.rewardService = rewardService;
    }

    @PostMapping
    @PreAuthorize("@perm.has('reward:create')")
    public Result<Long> create(@Valid @RequestBody RewardRequest request) {
        return Result.success(rewardService.create(request));
    }

    @GetMapping
    @PreAuthorize("@perm.has('reward:list')")
    public Result<PageResult<RewardVO>> page(RewardQuery query) {
        return Result.success(rewardService.page(query));
    }

    @GetMapping("/total")
    @PreAuthorize("@perm.has('reward:list')")
    public Result<BigDecimal> total() {
        return Result.success(rewardService.totalAmount());
    }
}