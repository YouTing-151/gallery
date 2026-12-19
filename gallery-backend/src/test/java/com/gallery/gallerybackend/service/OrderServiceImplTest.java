package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.common.BusinessException;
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
import com.gallery.gallerybackend.service.impl.OrderServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 订单单元测试：扣库存、状态流转、越权
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OrderServiceImplTest {

    private static final Long USER_ID = 1L;

    @Mock
    private OrderMapper orderMapper;

    @Mock
    private GoodsMapper goodsMapper;

    @Mock
    private AddressMapper addressMapper;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private OrderServiceImpl orderService;

    private LoginUser user(String... roles) {
        return new LoginUser(USER_ID, "user01", "小夏", roles.length == 0 ? "user" : roles[0],
                List.of(roles.length == 0 ? new String[]{"user"} : roles), List.of());
    }

    private Goods goods(int stock, int status) {
        Goods goods = new Goods();
        goods.setId(5L);
        goods.setName("手绘胶带");
        goods.setPrice(new BigDecimal("19.90"));
        goods.setStock(stock);
        goods.setStatus(status);
        return goods;
    }

    private Address address(Long ownerId) {
        Address address = new Address();
        address.setId(7L);
        address.setUserId(ownerId);
        address.setReceiver("应杭夏");
        address.setPhone("13800138000");
        address.setDetailAddress("浙江省温州市瓯海区茶山街道温州理工学院");
        return address;
    }

    private Orders order(Long userId, String status) {
        Orders orders = new Orders();
        orders.setId(9L);
        orders.setOrderNo("2026113012000000011234");
        orders.setUserId(userId);
        orders.setGoodsId(5L);
        orders.setQuantity(2);
        orders.setTotalAmount(new BigDecimal("39.80"));
        orders.setStatus(status);
        return orders;
    }

    private OrderCreateRequest request(int quantity) {
        OrderCreateRequest request = new OrderCreateRequest();
        request.setGoodsId(5L);
        request.setQuantity(quantity);
        request.setAddressId(7L);
        return request;
    }

    @Test
    @DisplayName("下单成功：金额按单价×数量计算，状态为待付款")
    void createCalculatesAmountAndPendingStatus() {
        try (MockedStatic<SecurityUtils> utils = Mockito.mockStatic(SecurityUtils.class)) {
            utils.when(SecurityUtils::currentUserId).thenReturn(USER_ID);
            when(goodsMapper.selectById(5L)).thenReturn(goods(100, 1));
            when(addressMapper.selectById(7L)).thenReturn(address(USER_ID));
            when(goodsMapper.deductStock(5L, 3)).thenReturn(1);
            when(orderMapper.insert(any(Orders.class))).thenAnswer(invocation -> {
                Orders saved = invocation.getArgument(0);
                saved.setId(31L);
                return 1;
            });

            Long id = orderService.create(request(3));

            assertEquals(31L, id);
            ArgumentCaptor<Orders> captor = ArgumentCaptor.forClass(Orders.class);
            verify(orderMapper).insert(captor.capture());
            assertEquals(new BigDecimal("59.70"), captor.getValue().getTotalAmount());
            assertEquals("pending", captor.getValue().getStatus());
            assertEquals("应杭夏", captor.getValue().getReceiver());
            assertTrue(captor.getValue().getOrderNo().length() >= 18);
        }
    }

    @Test
    @DisplayName("库存不足：扣减返回 0 时抛业务异常，且不生成订单")
    void createFailsWhenStockNotEnough() {
        try (MockedStatic<SecurityUtils> utils = Mockito.mockStatic(SecurityUtils.class)) {
            utils.when(SecurityUtils::currentUserId).thenReturn(USER_ID);
            when(goodsMapper.selectById(5L)).thenReturn(goods(1, 1));
            when(addressMapper.selectById(7L)).thenReturn(address(USER_ID));
            when(goodsMapper.deductStock(5L, 5)).thenReturn(0);

            BusinessException ex = assertThrows(BusinessException.class, () -> orderService.create(request(5)));

            assertTrue(ex.getMessage().contains("库存不足"));
            verify(orderMapper, never()).insert(any());
        }
    }

    @Test
    @DisplayName("商品已下架：拒绝下单")
    void createRejectsOffShelfGoods() {
        try (MockedStatic<SecurityUtils> utils = Mockito.mockStatic(SecurityUtils.class)) {
            utils.when(SecurityUtils::currentUserId).thenReturn(USER_ID);
            when(goodsMapper.selectById(5L)).thenReturn(goods(100, 0));

            assertThrows(BusinessException.class, () -> orderService.create(request(1)));
            verify(goodsMapper, never()).deductStock(any(), anyInt());
        }
    }

    @Test
    @DisplayName("使用他人收货地址下单：越权拦截")
    void createRejectsOtherUserAddress() {
        try (MockedStatic<SecurityUtils> utils = Mockito.mockStatic(SecurityUtils.class)) {
            utils.when(SecurityUtils::currentUserId).thenReturn(USER_ID);
            when(goodsMapper.selectById(5L)).thenReturn(goods(100, 1));
            when(addressMapper.selectById(7L)).thenReturn(address(2L));

            assertThrows(BusinessException.class, () -> orderService.create(request(1)));
            verify(goodsMapper, never()).deductStock(any(), anyInt());
        }
    }

    @Test
    @DisplayName("支付：状态不是待付款时拒绝")
    void payRejectsWhenStatusNotPending() {
        try (MockedStatic<SecurityUtils> utils = Mockito.mockStatic(SecurityUtils.class)) {
            utils.when(SecurityUtils::currentUserId).thenReturn(USER_ID);
            when(orderMapper.selectById(9L)).thenReturn(order(USER_ID, "shipped"));

            assertThrows(BusinessException.class, () -> orderService.pay(9L));
            verify(orderMapper, never()).updateStatus(any(), any(), any());
        }
    }

    @Test
    @DisplayName("支付：条件更新返回 0（被别人改过）时提示刷新")
    void payFailsWhenConcurrentChange() {
        try (MockedStatic<SecurityUtils> utils = Mockito.mockStatic(SecurityUtils.class)) {
            utils.when(SecurityUtils::currentUserId).thenReturn(USER_ID);
            when(orderMapper.selectById(9L)).thenReturn(order(USER_ID, "pending"));
            when(orderMapper.updateStatus(9L, "pending", "paid")).thenReturn(0);

            BusinessException ex = assertThrows(BusinessException.class, () -> orderService.pay(9L));
            assertTrue(ex.getMessage().contains("状态已变更"));
        }
    }

    @Test
    @DisplayName("支付他人订单：越权拦截")
    void payOtherUserOrderIsForbidden() {
        try (MockedStatic<SecurityUtils> utils = Mockito.mockStatic(SecurityUtils.class)) {
            utils.when(SecurityUtils::currentUserId).thenReturn(USER_ID);
            when(orderMapper.selectById(9L)).thenReturn(order(2L, "pending"));

            assertThrows(BusinessException.class, () -> orderService.pay(9L));
            verify(orderMapper, never()).updateStatus(any(), any(), any());
        }
    }

    @Test
    @DisplayName("发货：普通用户没有发货权限")
    void shipRejectsNormalUser() {
        try (MockedStatic<SecurityUtils> utils = Mockito.mockStatic(SecurityUtils.class)) {
            utils.when(SecurityUtils::currentUser).thenReturn(user("user"));
            when(orderMapper.selectById(9L)).thenReturn(order(2L, "paid"));

            assertThrows(BusinessException.class, () -> orderService.ship(9L));
            verify(orderMapper, never()).updateStatus(any(), any(), any());
        }
    }

    @Test
    @DisplayName("发货：客服给已付款订单发货成功")
    void shipWorksForServiceRole() {
        try (MockedStatic<SecurityUtils> utils = Mockito.mockStatic(SecurityUtils.class)) {
            utils.when(SecurityUtils::currentUser).thenReturn(user("service"));
            when(orderMapper.selectById(9L)).thenReturn(order(2L, "paid"));
            when(orderMapper.updateStatus(9L, "paid", "shipped")).thenReturn(1);

            orderService.ship(9L);

            verify(orderMapper).updateStatus(9L, "paid", "shipped");
        }
    }

    @Test
    @DisplayName("取消订单：状态改为 cancelled 并回补库存")
    void cancelRestoresStock() {
        try (MockedStatic<SecurityUtils> utils = Mockito.mockStatic(SecurityUtils.class)) {
            utils.when(SecurityUtils::currentUserId).thenReturn(USER_ID);
            when(orderMapper.selectById(9L)).thenReturn(order(USER_ID, "pending"));
            when(orderMapper.updateStatus(9L, "pending", "cancelled")).thenReturn(1);

            orderService.cancel(9L);

            verify(orderMapper).updateStatus(9L, "pending", "cancelled");
            verify(goodsMapper).restoreStock(5L, 2);
        }
    }

    @Test
    @DisplayName("取消订单：已付款订单不能直接取消")
    void cancelRejectsPaidOrder() {
        try (MockedStatic<SecurityUtils> utils = Mockito.mockStatic(SecurityUtils.class)) {
            utils.when(SecurityUtils::currentUserId).thenReturn(USER_ID);
            when(orderMapper.selectById(9L)).thenReturn(order(USER_ID, "paid"));

            assertThrows(BusinessException.class, () -> orderService.cancel(9L));
            verify(goodsMapper, never()).restoreStock(any(), anyInt());
        }
    }

    @Test
    @DisplayName("订单列表：客服查全站（userId 传 null）")
    void pageForStaffQueriesAll() {
        try (MockedStatic<SecurityUtils> utils = Mockito.mockStatic(SecurityUtils.class)) {
            utils.when(SecurityUtils::currentUser).thenReturn(user("service"));
            utils.when(SecurityUtils::currentUserId).thenReturn(USER_ID);
            OrderQuery query = new OrderQuery();
            when(orderMapper.selectPage(any(), any(), any(), anyInt(), anyInt()))
                    .thenReturn(List.of(order(2L, "paid")));
            when(orderMapper.countPage(any(), any(), any())).thenReturn(1);

            PageResult<OrderVO> result = orderService.page(query);

            assertEquals(1, result.getTotal());
            assertEquals("paid", result.getList().get(0).getStatus());
        }
    }

    @Test
    @DisplayName("订单列表：普通用户只查自己的订单")
    void pageForUserFiltersByUserId() {
        try (MockedStatic<SecurityUtils> utils = Mockito.mockStatic(SecurityUtils.class)) {
            utils.when(SecurityUtils::currentUser).thenReturn(user("user"));
            utils.when(SecurityUtils::currentUserId).thenReturn(USER_ID);
            OrderQuery query = new OrderQuery();
            when(orderMapper.selectPage(any(), any(), any(), anyInt(), anyInt()))
                    .thenReturn(List.of(order(USER_ID, "pending")));
            when(orderMapper.countPage(any(), any(), any())).thenReturn(1);

            PageResult<OrderVO> result = orderService.page(query);

            assertEquals(1, result.getTotal());
            ArgumentCaptor<Long> userIdCaptor = ArgumentCaptor.forClass(Long.class);
            verify(orderMapper).selectPage(userIdCaptor.capture(), any(), any(), anyInt(), anyInt());
            assertEquals(USER_ID, userIdCaptor.getValue());
        }
    }

    @Test
    @DisplayName("订单详情：不能查看他人订单")
    void detailOtherUserOrderIsForbidden() {
        try (MockedStatic<SecurityUtils> utils = Mockito.mockStatic(SecurityUtils.class)) {
            utils.when(SecurityUtils::currentUser).thenReturn(user("user"));
            when(orderMapper.selectById(9L)).thenReturn(order(2L, "pending"));

            assertThrows(BusinessException.class, () -> orderService.detail(9L));
        }
    }
}