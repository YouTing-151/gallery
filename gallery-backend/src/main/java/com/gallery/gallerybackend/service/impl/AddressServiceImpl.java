package com.gallery.gallerybackend.service.impl;

import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.common.ResultCode;
import com.gallery.gallerybackend.dto.AddressRequest;
import com.gallery.gallerybackend.dto.AddressVO;
import com.gallery.gallerybackend.entity.Address;
import com.gallery.gallerybackend.mapper.AddressMapper;
import com.gallery.gallerybackend.security.SecurityUtils;
import com.gallery.gallerybackend.service.AddressService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 收货地址实现：增删改查 + 默认地址切换 + 水平越权防护
 */
@Service
public class AddressServiceImpl implements AddressService {

    private final AddressMapper addressMapper;

    public AddressServiceImpl(AddressMapper addressMapper) {
        this.addressMapper = addressMapper;
    }

    @Override
    public List<AddressVO> listMine() {
        List<Address> addresses = addressMapper.selectByUserId(SecurityUtils.currentUserId());
        List<AddressVO> list = new ArrayList<>();
        for (Address address : addresses) {
            list.add(toVO(address));
        }
        return list;
    }

    @Override
    @Transactional
    public Long create(AddressRequest request) {
        Long userId = SecurityUtils.currentUserId();
        Address address = new Address();
        address.setUserId(userId);
        address.setReceiver(request.getReceiver());
        address.setPhone(request.getPhone());
        address.setDetailAddress(request.getDetailAddress());
        Integer isDefault = request.getIsDefault() == null ? 0 : request.getIsDefault();
        address.setIsDefault(isDefault);
        if (isDefault == 1) {
            addressMapper.clearDefault(userId);
        }
        addressMapper.insert(address);
        return address.getId();
    }

    @Override
    @Transactional
    public void update(Long id, AddressRequest request) {
        Address address = getOwned(id);
        address.setReceiver(request.getReceiver());
        address.setPhone(request.getPhone());
        address.setDetailAddress(request.getDetailAddress());
        Integer isDefault = request.getIsDefault() == null ? address.getIsDefault() : request.getIsDefault();
        address.setIsDefault(isDefault);
        if (isDefault == 1) {
            addressMapper.clearDefault(address.getUserId());
        }
        addressMapper.update(address);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Address address = getOwned(id);
        addressMapper.deleteById(address.getId());
    }

    @Override
    @Transactional
    public void setDefault(Long id) {
        Address address = getOwned(id);
        addressMapper.clearDefault(address.getUserId());
        addressMapper.setDefault(id);
    }

    /** 只能操作自己的地址：改 URL 里的 id 也拿不到别人的数据 */
    private Address getOwned(Long id) {
        Address address = addressMapper.selectById(id);
        if (address == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "地址不存在");
        }
        if (!address.getUserId().equals(SecurityUtils.currentUserId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权操作他人的收货地址");
        }
        return address;
    }

    private AddressVO toVO(Address address) {
        AddressVO vo = new AddressVO();
        vo.setId(address.getId());
        vo.setReceiver(address.getReceiver());
        vo.setPhone(address.getPhone());
        vo.setDetailAddress(address.getDetailAddress());
        vo.setIsDefault(address.getIsDefault());
        return vo;
    }
}