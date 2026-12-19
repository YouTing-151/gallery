package com.gallery.gallerybackend.service.impl;

import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.common.ResultCode;
import com.gallery.gallerybackend.dto.OrderCreateRequest;
import com.gallery.gallerybackend.dto.OrderQuery;
import com.gallery.gallerybackend.dto.OrderVO;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.entity.Address;
import com.gallery.gallerybackend.entity.Goods;
import com.gallery.gallerybackend.entity.Orders;
import com.gallery.gallerybackend.mapper.AddressMapper;
import com.gallery.gallerybackend.mapper.GoodsMapper;
import com.gallery.gallerybackend.mapper.OrderMapper;
import com.gallery.gallerybackend.security.LoginUser;
import com.gallery.gallerybackend.security.SecurityUtils;
import com.gallery.gallerybackend.service.NotificationService;
import com.gallery.gallerybackend.service.OrderService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 订单实现：
 * 1) 下单先原子扣库存（UPDATE ... WHERE stock >= n），扣不动就抛异常回滚，避免超卖
 * 2) 状态流转用「带前置状态的条件更新」，防止两个人同时点导致状态被覆盖
 * 3) 用户只能操作自己的订单，客服/管理员查看全站
 */
@Service
public class OrderServiceImpl implements OrderService {

    private static final String PENDING = "pending";
    private static final String PAID = "paid";
    private static final String SHIPPED = "shipped";
    private static final String DONE = "done";
    private static final String CANCELLED = "cancelled";
    private static final String REFUNDED = "refunded";

    private static final DateTimeFormatter ORDER_NO_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final OrderMapper orderMapper;
    private final GoodsMapper goodsMapper;
    private final AddressMapper addressMapper;

    private final NotificationService notificationService;

    public OrderServiceImpl(OrderMapper orderMapper, GoodsMapper goodsMapper, AddressMapper addressMapper,
                            NotificationService notificationService) {
        this.orderMapper = orderMapper;
        this.goodsMapper = goodsMapper;
        this.addressMapper = addressMapper;
        this.notificationService = notificationService;
    }

    @Override
    @Transactional
    public Long create(OrderCreateRequest request) {
        Long userId = SecurityUtils.currentUserId();
        Goods goods = goodsMapper.selectById(request.getGoodsId());
        if (goods == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "商品不存在");
        }
        if (goods.getStatus() == null || goods.getStatus() != 1) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "商品已下架，无法下单");
        }
        Address address = addressMapper.selectById(request.getAddressId());
        if (address == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "收货地址不存在");
        }
        if (!address.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权使用他人的收货地址");
        }
        // 原子扣库存，返回 0 表示库存不足
        int deducted = goodsMapper.deductStock(goods.getId(), request.getQuantity());
        if (deducted == 0) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "库存不足，当前仅剩 " + goods.getStock() + " 件");
        }
        Orders orders = new Orders();
        orders.setOrderNo(generateOrderNo(userId));
        orders.setUserId(userId);
        orders.setGoodsId(goods.getId());
        orders.setQuantity(request.getQuantity());
        orders.setTotalAmount(goods.getPrice().multiply(BigDecimal.valueOf(request.getQuantity())));
        orders.setReceiver(address.getReceiver());
        orders.setPhone(address.getPhone());
        orders.setAddress(address.getDetailAddress());
        orders.setStatus(PENDING);
        orderMapper.insert(orders);
        notificationService.notify(userId, "order", "订单已创建",
                "订单 " + orders.getOrderNo() + "（" + goods.getName() + " ×" + orders.getQuantity()
                        + "，¥" + orders.getTotalAmount() + "）已创建，请尽快支付", "/orders");
        notificationService.notifyPermission("order:list", userId, "order", "新订单待支付",
                "订单 " + orders.getOrderNo() + "（¥" + orders.getTotalAmount() + "）等待用户支付", "/admin/orders");
        return orders.getId();
    }

    @Override
    @Transactional
    public void pay(Long id) {
        Orders orders = getOwned(id);
        changeStatus(orders, PENDING, PAID, "只有待付款订单可以支付");
        notificationService.notify(orders.getUserId(), "order", "支付成功",
                "订单 " + orders.getOrderNo() + " 已支付 ¥" + orders.getTotalAmount() + "，等待发货", "/orders");
        notificationService.notifyPermission("order:list", orders.getUserId(), "order", "订单已付款待发货",
                "订单 " + orders.getOrderNo() + "（¥" + orders.getTotalAmount() + "）已付款，请及时发货", "/admin/orders");
    }

    @Override
    @Transactional
    public void ship(Long id) {
        Orders orders = getExisting(id);
        if (!isStaff()) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只有客服或管理员可以发货");
        }
        changeStatus(orders, PAID, SHIPPED, "只有已付款订单可以发货");
        notificationService.notify(orders.getUserId(), "order", "订单已发货",
                "订单 " + orders.getOrderNo() + " 已发货，请注意查收", "/orders");
    }

    @Override
    @Transactional
    public void complete(Long id) {
        Orders orders = getOwned(id);
        changeStatus(orders, SHIPPED, DONE, "只有已发货订单可以确认收货");
        notificationService.notify(orders.getUserId(), "order", "订单已完成",
                "订单 " + orders.getOrderNo() + " 已确认收货，感谢你的购买", "/orders");
    }

    @Override
    @Transactional
    public void cancel(Long id) {
        // 普通用户只能取消自己的待付款订单；客服/管理员/博主可以帮用户关闭待付款订单
        Orders orders = isStaff() ? getExisting(id) : getOwned(id);
        if (CANCELLED.equals(orders.getStatus())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "订单已取消，请勿重复操作");
        }
        changeStatus(orders, PENDING, CANCELLED, "只有待付款订单可以取消，已付款请走退货退款");
        // 取消成功后回补库存
        goodsMapper.restoreStock(orders.getGoodsId(), orders.getQuantity());
        if (!orders.getUserId().equals(SecurityUtils.currentUserId())) {
            notificationService.notify(orders.getUserId(), "order", "订单已取消",
                    "订单 " + orders.getOrderNo() + " 已被取消，库存已回补", "/orders");
        }
    }

    @Override
    @Transactional
    public void refund(Long id) {
        Orders orders = getExisting(id);
        if (!isStaff()) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只有客服、管理员或博主可以处理退货退款");
        }
        String status = orders.getStatus();
        if (!PAID.equals(status) && !SHIPPED.equals(status)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "只有已付款或已发货的订单可以退货退款");
        }
        int rows = orderMapper.updateStatus(id, status, REFUNDED);
        if (rows == 0) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "订单状态已变更，请刷新后重试");
        }
        // 退款成功回补库存
        goodsMapper.restoreStock(orders.getGoodsId(), orders.getQuantity());
        notificationService.notify(orders.getUserId(), "order", "订单已退款",
                "订单 " + orders.getOrderNo() + " 已退款 ¥" + orders.getTotalAmount() + "，库存已回补", "/orders");
    }

    @Override
    public PageResult<OrderVO> page(OrderQuery query) {
        Long userId = isStaff() ? null : SecurityUtils.currentUserId();
        List<Orders> orders = orderMapper.selectPage(userId, query.getStatus(), query.getKeyword(),
                query.getOffset(), query.getSize());
        int total = orderMapper.countPage(userId, query.getStatus(), query.getKeyword());
        List<OrderVO> list = new ArrayList<>();
        for (Orders item : orders) {
            list.add(toVO(item));
        }
        return PageResult.of(list, total, query.getPage(), query.getSize());
    }

    @Override
    public OrderVO detail(Long id) {
        Orders orders = getExisting(id);
        if (!isStaff() && !orders.getUserId().equals(SecurityUtils.currentUserId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权查看他人的订单");
        }
        return toVO(orders);
    }

    /** 条件更新：状态不匹配说明已被别人改过 */
    private void changeStatus(Orders orders, String expect, String target, String errorMessage) {
        if (!expect.equals(orders.getStatus())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, errorMessage);
        }
        int rows = orderMapper.updateStatus(orders.getId(), expect, target);
        if (rows == 0) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "订单状态已变更，请刷新后重试");
        }
    }

    private Orders getExisting(Long id) {
        Orders orders = orderMapper.selectById(id);
        if (orders == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "订单不存在");
        }
        return orders;
    }

    private Orders getOwned(Long id) {
        Orders orders = getExisting(id);
        if (!orders.getUserId().equals(SecurityUtils.currentUserId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权操作他人的订单");
        }
        return orders;
    }

    private boolean isStaff() {
        LoginUser user = SecurityUtils.currentUser();
        if (user == null) {
            return false;
        }
        List<String> roles = user.getRoles();
        return roles != null && (roles.contains("service") || roles.contains("admin") || roles.contains("blogger"));
    }

    /** 订单号：时间戳 + 用户尾号 + 4 位随机数，业务上保证唯一 */
    private String generateOrderNo(Long userId) {
        String time = LocalDateTime.now().format(ORDER_NO_FORMAT);
        String tail = String.format("%04d", userId % 10000);
        int random = ThreadLocalRandom.current().nextInt(1000, 10000);
        return time + tail + random;
    }

    private OrderVO toVO(Orders orders) {
        OrderVO vo = new OrderVO();
        vo.setId(orders.getId());
        vo.setOrderNo(orders.getOrderNo());
        vo.setGoodsId(orders.getGoodsId());
        vo.setQuantity(orders.getQuantity());
        vo.setTotalAmount(orders.getTotalAmount());
        vo.setReceiver(orders.getReceiver());
        vo.setPhone(orders.getPhone());
        vo.setAddress(orders.getAddress());
        vo.setStatus(orders.getStatus());
        vo.setCreateTime(orders.getCreateTime());
        Goods goods = goodsMapper.selectById(orders.getGoodsId());
        if (goods != null) {
            vo.setGoodsName(goods.getName());
        }
        return vo;
    }
}