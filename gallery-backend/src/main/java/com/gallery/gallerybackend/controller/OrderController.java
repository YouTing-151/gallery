package com.gallery.gallerybackend.controller;

import com.gallery.gallerybackend.common.Result;
import com.gallery.gallerybackend.dto.OrderCreateRequest;
import com.gallery.gallerybackend.dto.OrderQuery;
import com.gallery.gallerybackend.dto.OrderVO;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 订单接口：状态流转 pending -> paid -> shipped -> done / cancelled / refunded
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @PreAuthorize("@perm.has('order:create')")
    public Result<Long> create(@Valid @RequestBody OrderCreateRequest request) {
        return Result.success(orderService.create(request));
    }

    @GetMapping
    @PreAuthorize("@perm.has('order:list')")
    public Result<PageResult<OrderVO>> page(OrderQuery query) {
        return Result.success(orderService.page(query));
    }

    @GetMapping("/{id}")
    @PreAuthorize("@perm.has('order:detail')")
    public Result<OrderVO> detail(@PathVariable Long id) {
        return Result.success(orderService.detail(id));
    }

    @PutMapping("/{id}/pay")
    @PreAuthorize("@perm.has('order:pay')")
    public Result<Void> pay(@PathVariable Long id) {
        orderService.pay(id);
        return Result.success();
    }

    @PutMapping("/{id}/ship")
    @PreAuthorize("@perm.has('order:ship')")
    public Result<Void> ship(@PathVariable Long id) {
        orderService.ship(id);
        return Result.success();
    }

    @PutMapping("/{id}/complete")
    @PreAuthorize("@perm.has('order:complete')")
    public Result<Void> complete(@PathVariable Long id) {
        orderService.complete(id);
        return Result.success();
    }

    @PutMapping("/{id}/cancel")
    @PreAuthorize("@perm.has('order:cancel')")
    public Result<Void> cancel(@PathVariable Long id) {
        orderService.cancel(id);
        return Result.success();
    }

    /** 客服操作：退货退款（已付款/已发货 → 已退款，回补库存） */
    @PutMapping("/{id}/refund")
    @PreAuthorize("@perm.has('order:refund')")
    public Result<Void> refund(@PathVariable Long id) {
        orderService.refund(id);
        return Result.success();
    }
}