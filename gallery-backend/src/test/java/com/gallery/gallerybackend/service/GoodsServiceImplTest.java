package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.dto.GoodsQuery;
import com.gallery.gallerybackend.dto.GoodsRequest;
import com.gallery.gallerybackend.dto.GoodsStockRequest;
import com.gallery.gallerybackend.dto.GoodsVO;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.entity.Goods;
import com.gallery.gallerybackend.mapper.GoodsMapper;
import com.gallery.gallerybackend.service.impl.GoodsServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 商品业务单元测试
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GoodsServiceImplTest {

    @Mock
    private GoodsMapper goodsMapper;

    @InjectMocks
    private GoodsServiceImpl goodsService;

    private GoodsRequest buildRequest(Integer status) {
        GoodsRequest request = new GoodsRequest();
        request.setName("手绘胶带");
        request.setCover("https://img.example.com/t1.jpg");
        request.setDescription("原创手绘胶带");
        request.setPrice(new BigDecimal("19.90"));
        request.setStock(100);
        request.setStatus(status);
        return request;
    }

    private Goods buildGoods(Long id, Integer stock) {
        Goods goods = new Goods();
        goods.setId(id);
        goods.setName("手绘胶带");
        goods.setPrice(new BigDecimal("19.90"));
        goods.setStock(stock);
        goods.setStatus(1);
        return goods;
    }

    @Test
    @DisplayName("新增商品：未传状态时默认上架，并回传生成的主键")
    void createDefaultsToOnShelf() {
        when(goodsMapper.insert(any(Goods.class))).thenAnswer(invocation -> {
            Goods goods = invocation.getArgument(0);
            goods.setId(66L);
            return 1;
        });

        Long id = goodsService.create(buildRequest(null));

        assertEquals(66L, id);
        ArgumentCaptor<Goods> captor = ArgumentCaptor.forClass(Goods.class);
        verify(goodsMapper).insert(captor.capture());
        assertEquals(1, captor.getValue().getStatus());
        assertEquals(100, captor.getValue().getStock());
    }

    @Test
    @DisplayName("新增商品：显式传 0 时保存为下架，不被默认值覆盖")
    void createKeepsExplicitOffShelf() {
        when(goodsMapper.insert(any(Goods.class))).thenAnswer(invocation -> {
            Goods goods = invocation.getArgument(0);
            goods.setId(67L);
            return 1;
        });

        goodsService.create(buildRequest(0));

        ArgumentCaptor<Goods> captor = ArgumentCaptor.forClass(Goods.class);
        verify(goodsMapper).insert(captor.capture());
        assertEquals(0, captor.getValue().getStatus());
    }

    @Test
    @DisplayName("商品分页：返回列表与总数，页码超界不会报错")
    void pageReturnsListAndTotal() {
        GoodsQuery query = new GoodsQuery();
        query.setPage(2);
        query.setSize(5);
        query.setKeyword("胶带");
        query.setStatus(1);
        when(goodsMapper.selectPage(eq("胶带"), eq(1), eq(5), eq(5)))
                .thenReturn(List.of(buildGoods(1L, 10), buildGoods(2L, 20)));
        when(goodsMapper.countPage(eq("胶带"), eq(1))).thenReturn(12);

        PageResult<GoodsVO> result = goodsService.page(query);

        assertEquals(12, result.getTotal());
        assertEquals(2, result.getList().size());
        assertEquals("手绘胶带", result.getList().get(0).getName());
    }

    @Test
    @DisplayName("查询不存在的商品抛业务异常，且不写库")
    void detailThrowsWhenGoodsMissing() {
        when(goodsMapper.selectById(99L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class, () -> goodsService.detail(99L));

        assertTrue(ex.getMessage().contains("商品不存在"));
        verify(goodsMapper, never()).updateStatus(any(), anyInt());
    }

    @Test
    @DisplayName("非法状态值（2）被拒绝，不会写入数据库")
    void updateStatusRejectsIllegalValue() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> goodsService.updateStatus(1L, 2));

        assertTrue(ex.getMessage().contains("0 或 1"));
        verify(goodsMapper, never()).updateStatus(any(), anyInt());
    }

    @Test
    @DisplayName("客服改价改库存：校验商品存在后写库")
    void updatePriceAndStockWritesThrough() {
        when(goodsMapper.selectById(3L)).thenReturn(buildGoods(3L, 50));
        GoodsStockRequest request = new GoodsStockRequest();
        request.setPrice(new BigDecimal("9.90"));
        request.setStock(0);

        goodsService.updatePriceAndStock(3L, request);

        verify(goodsMapper).updatePriceAndStock(3L, new BigDecimal("9.90"), 0);
    }

    @Test
    @DisplayName("删除商品：先校验存在再删除，防止误删空主键")
    void deleteChecksExistenceFirst() {
        when(goodsMapper.selectById(4L)).thenReturn(buildGoods(4L, 1));

        goodsService.delete(4L);

        verify(goodsMapper).deleteById(4L);
    }
}