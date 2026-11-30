package com.gallery.gallerybackend.service.impl;

import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.common.ResultCode;
import com.gallery.gallerybackend.dto.GoodsQuery;
import com.gallery.gallerybackend.dto.GoodsRequest;
import com.gallery.gallerybackend.dto.GoodsStockRequest;
import com.gallery.gallerybackend.dto.GoodsVO;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.entity.Goods;
import com.gallery.gallerybackend.mapper.GoodsMapper;
import com.gallery.gallerybackend.service.GoodsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 商品业务实现：分页搜索、上下架、改价改库存
 */
@Service
public class GoodsServiceImpl implements GoodsService {

    private final GoodsMapper goodsMapper;

    public GoodsServiceImpl(GoodsMapper goodsMapper) {
        this.goodsMapper = goodsMapper;
    }

    @Override
    public PageResult<GoodsVO> page(GoodsQuery query) {
        List<Goods> goods = goodsMapper.selectPage(query.getKeyword(), query.getStatus(),
                query.getOffset(), query.getSize());
        int total = goodsMapper.countPage(query.getKeyword(), query.getStatus());
        List<GoodsVO> list = new ArrayList<>();
        for (Goods item : goods) {
            list.add(toVO(item));
        }
        return PageResult.of(list, total, query.getPage(), query.getSize());
    }

    @Override
    public GoodsVO detail(Long id) {
        return toVO(getExisting(id));
    }

    @Override
    @Transactional
    public Long create(GoodsRequest request) {
        Goods goods = new Goods();
        goods.setName(request.getName());
        goods.setCover(request.getCover());
        goods.setDescription(request.getDescription());
        goods.setPrice(request.getPrice());
        goods.setStock(request.getStock());
        goods.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        goodsMapper.insert(goods);
        return goods.getId();
    }

    @Override
    @Transactional
    public void update(Long id, GoodsRequest request) {
        Goods goods = getExisting(id);
        goods.setName(request.getName());
        goods.setCover(request.getCover());
        goods.setDescription(request.getDescription());
        goods.setPrice(request.getPrice());
        goods.setStock(request.getStock());
        goods.setStatus(request.getStatus() == null ? goods.getStatus() : request.getStatus());
        goodsMapper.update(goods);
    }

    @Override
    @Transactional
    public void updateStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "状态只能是 0 或 1");
        }
        getExisting(id);
        goodsMapper.updateStatus(id, status);
    }

    @Override
    @Transactional
    public void updatePriceAndStock(Long id, GoodsStockRequest request) {
        getExisting(id);
        goodsMapper.updatePriceAndStock(id, request.getPrice(), request.getStock());
    }

    @Override
    @Transactional
    public void delete(Long id) {
        getExisting(id);
        goodsMapper.deleteById(id);
    }

    private Goods getExisting(Long id) {
        Goods goods = goodsMapper.selectById(id);
        if (goods == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "商品不存在");
        }
        return goods;
    }

    private GoodsVO toVO(Goods goods) {
        GoodsVO vo = new GoodsVO();
        vo.setId(goods.getId());
        vo.setName(goods.getName());
        vo.setCover(goods.getCover());
        vo.setDescription(goods.getDescription());
        vo.setPrice(goods.getPrice());
        vo.setStock(goods.getStock());
        vo.setStatus(goods.getStatus());
        vo.setCreateTime(goods.getCreateTime());
        return vo;
    }
}