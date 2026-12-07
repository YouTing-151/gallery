package com.gallery.gallerybackend.controller;

import com.gallery.gallerybackend.common.Result;
import com.gallery.gallerybackend.common.audit.Audit;
import com.gallery.gallerybackend.dto.GoodsQuery;
import com.gallery.gallerybackend.dto.GoodsRequest;
import com.gallery.gallerybackend.dto.GoodsStockRequest;
import com.gallery.gallerybackend.dto.GoodsVO;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.service.GoodsService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小店商品接口
 */
@RestController
@RequestMapping("/api/goods")
public class GoodsController {

    private final GoodsService goodsService;

    public GoodsController(GoodsService goodsService) {
        this.goodsService = goodsService;
    }

    @GetMapping
    @PreAuthorize("@perm.has('goods:list')")
    public Result<PageResult<GoodsVO>> page(GoodsQuery query) {
        return Result.success(goodsService.page(query));
    }

    @GetMapping("/{id}")
    @PreAuthorize("@perm.has('goods:list')")
    public Result<GoodsVO> detail(@PathVariable Long id) {
        return Result.success(goodsService.detail(id));
    }

    @PostMapping
    @PreAuthorize("@perm.has('goods:create')")
    @Audit(module = "商品管理", action = "新增商品")
    public Result<Long> create(@Valid @RequestBody GoodsRequest request) {
        return Result.success(goodsService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@perm.has('goods:update')")
    @Audit(module = "商品管理", action = "修改商品")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody GoodsRequest request) {
        goodsService.update(id, request);
        return Result.success();
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("@perm.has('goods:status')")
    @Audit(module = "商品管理", action = "上下架商品")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        goodsService.updateStatus(id, status);
        return Result.success();
    }

    @PutMapping("/{id}/stock")
    @PreAuthorize("@perm.has('goods:stock')")
    @Audit(module = "商品管理", action = "改价改库存")
    public Result<Void> updateStock(@PathVariable Long id, @Valid @RequestBody GoodsStockRequest request) {
        goodsService.updatePriceAndStock(id, request);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@perm.has('goods:delete')")
    @Audit(module = "商品管理", action = "删除商品")
    public Result<Void> delete(@PathVariable Long id) {
        goodsService.delete(id);
        return Result.success();
    }
}
