package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.dto.AddressRequest;
import com.gallery.gallerybackend.dto.AddressVO;
import com.gallery.gallerybackend.entity.Address;
import com.gallery.gallerybackend.mapper.AddressMapper;
import com.gallery.gallerybackend.security.SecurityUtils;
import com.gallery.gallerybackend.service.impl.AddressServiceImpl;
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

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 收货地址单元测试：重点覆盖水平越权（改 id 访问他人地址）
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AddressServiceImplTest {

    @Mock
    private AddressMapper addressMapper;

    @InjectMocks
    private AddressServiceImpl addressService;

    private AddressRequest buildRequest(Integer isDefault) {
        AddressRequest request = new AddressRequest();
        request.setReceiver("应杭夏");
        request.setPhone("13800138000");
        request.setDetailAddress("浙江省温州市瓯海区茶山街道温州理工学院");
        request.setIsDefault(isDefault);
        return request;
    }

    private Address buildAddress(Long id, Long userId, Integer isDefault) {
        Address address = new Address();
        address.setId(id);
        address.setUserId(userId);
        address.setReceiver("应杭夏");
        address.setPhone("13800138000");
        address.setDetailAddress("浙江省温州市瓯海区茶山街道温州理工学院");
        address.setIsDefault(isDefault);
        return address;
    }

    @Test
    @DisplayName("新增默认地址：先清空旧默认，再落库并回填主键")
    void createDefaultClearsOldDefault() {
        try (MockedStatic<SecurityUtils> utils = Mockito.mockStatic(SecurityUtils.class)) {
            utils.when(SecurityUtils::currentUserId).thenReturn(1L);
            when(addressMapper.insert(any(Address.class))).thenAnswer(invocation -> {
                Address address = invocation.getArgument(0);
                address.setId(21L);
                return 1;
            });

            Long id = addressService.create(buildRequest(1));

            assertEquals(21L, id);
            verify(addressMapper).clearDefault(1L);
            ArgumentCaptor<Address> captor = ArgumentCaptor.forClass(Address.class);
            verify(addressMapper).insert(captor.capture());
            assertEquals(1L, captor.getValue().getUserId());
            assertEquals(1, captor.getValue().getIsDefault());
        }
    }

    @Test
    @DisplayName("新增普通地址：不清空默认地址")
    void createNormalDoesNotTouchDefault() {
        try (MockedStatic<SecurityUtils> utils = Mockito.mockStatic(SecurityUtils.class)) {
            utils.when(SecurityUtils::currentUserId).thenReturn(1L);
            when(addressMapper.insert(any(Address.class))).thenAnswer(invocation -> {
                Address address = invocation.getArgument(0);
                address.setId(22L);
                return 1;
            });

            addressService.create(buildRequest(null));

            verify(addressMapper, never()).clearDefault(any());
        }
    }

    @Test
    @DisplayName("越权修改他人地址：抛出无权限异常且不写库")
    void updateOtherUserAddressIsForbidden() {
        try (MockedStatic<SecurityUtils> utils = Mockito.mockStatic(SecurityUtils.class)) {
            utils.when(SecurityUtils::currentUserId).thenReturn(1L);
            when(addressMapper.selectById(8L)).thenReturn(buildAddress(8L, 2L, 0));

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> addressService.update(8L, buildRequest(0)));

            assertTrue(ex.getMessage().contains("无权操作"));
            verify(addressMapper, never()).update(any(Address.class));
        }
    }

    @Test
    @DisplayName("越权删除他人地址：被拦截")
    void deleteOtherUserAddressIsForbidden() {
        try (MockedStatic<SecurityUtils> utils = Mockito.mockStatic(SecurityUtils.class)) {
            utils.when(SecurityUtils::currentUserId).thenReturn(1L);
            when(addressMapper.selectById(9L)).thenReturn(buildAddress(9L, 2L, 0));

            assertThrows(BusinessException.class, () -> addressService.delete(9L));

            verify(addressMapper, never()).deleteById(any());
        }
    }

    @Test
    @DisplayName("地址不存在时返回业务异常，而不是空指针")
    void deleteMissingAddressThrows() {
        try (MockedStatic<SecurityUtils> utils = Mockito.mockStatic(SecurityUtils.class)) {
            utils.when(SecurityUtils::currentUserId).thenReturn(1L);
            when(addressMapper.selectById(10L)).thenReturn(null);

            assertThrows(BusinessException.class, () -> addressService.delete(10L));
        }
    }

    @Test
    @DisplayName("切换默认地址：先清空该用户全部默认，再置当前为默认")
    void setDefaultClearsThenSets() {
        try (MockedStatic<SecurityUtils> utils = Mockito.mockStatic(SecurityUtils.class)) {
            utils.when(SecurityUtils::currentUserId).thenReturn(1L);
            when(addressMapper.selectById(11L)).thenReturn(buildAddress(11L, 1L, 0));

            addressService.setDefault(11L);

            verify(addressMapper).clearDefault(1L);
            verify(addressMapper).setDefault(11L);
        }
    }

    @Test
    @DisplayName("我的地址列表按默认优先返回")
    void listMineMapsToVO() {
        try (MockedStatic<SecurityUtils> utils = Mockito.mockStatic(SecurityUtils.class)) {
            utils.when(SecurityUtils::currentUserId).thenReturn(1L);
            when(addressMapper.selectByUserId(1L)).thenReturn(
                    List.of(buildAddress(12L, 1L, 1), buildAddress(13L, 1L, 0)));

            List<AddressVO> list = addressService.listMine();

            assertEquals(2, list.size());
            assertEquals(1, list.get(0).getIsDefault());
        }
    }
}