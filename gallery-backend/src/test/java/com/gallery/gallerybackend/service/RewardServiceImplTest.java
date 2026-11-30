package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.dto.RewardQuery;
import com.gallery.gallerybackend.dto.RewardRequest;
import com.gallery.gallerybackend.dto.RewardVO;
import com.gallery.gallerybackend.entity.Reward;
import com.gallery.gallerybackend.entity.User;
import com.gallery.gallerybackend.mapper.RewardMapper;
import com.gallery.gallerybackend.mapper.UserMapper;
import com.gallery.gallerybackend.security.LoginUser;
import com.gallery.gallerybackend.security.SecurityUtils;
import com.gallery.gallerybackend.service.impl.RewardServiceImpl;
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
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 打赏单元测试：目标博主由服务端解析、不能自赏、金额精度
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RewardServiceImplTest {

    private static final Long USER_ID = 1L;

    @Mock
    private RewardMapper rewardMapper;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private RewardServiceImpl rewardService;

    private User blogger(Long id) {
        User user = new User();
        user.setId(id);
        user.setAccount("blogger01");
        user.setNickname("听雨");
        user.setRole("blogger");
        return user;
    }

    private RewardRequest request(String amount) {
        RewardRequest request = new RewardRequest();
        request.setAmount(new BigDecimal(amount));
        return request;
    }

    @Test
    @DisplayName("打赏：博主由服务端按角色解析，不信任前端传入")
    void createResolvesBloggerFromRole() {
        try (MockedStatic<SecurityUtils> utils = Mockito.mockStatic(SecurityUtils.class)) {
            utils.when(SecurityUtils::currentUserId).thenReturn(USER_ID);
            when(userMapper.selectByRole("blogger")).thenReturn(blogger(2L));
            when(rewardMapper.insert(any(Reward.class))).thenAnswer(invocation -> {
                Reward reward = invocation.getArgument(0);
                reward.setId(51L);
                return 1;
            });

            Long id = rewardService.create(request("9.90"));

            assertEquals(51L, id);
            ArgumentCaptor<Reward> captor = ArgumentCaptor.forClass(Reward.class);
            verify(rewardMapper).insert(captor.capture());
            assertEquals(2L, captor.getValue().getBloggerId());
            assertEquals(USER_ID, captor.getValue().getUserId());
        }
    }

    @Test
    @DisplayName("打赏：博主不能给自己打赏")
    void bloggerCannotRewardSelf() {
        try (MockedStatic<SecurityUtils> utils = Mockito.mockStatic(SecurityUtils.class)) {
            utils.when(SecurityUtils::currentUserId).thenReturn(2L);
            when(userMapper.selectByRole("blogger")).thenReturn(blogger(2L));

            BusinessException ex = assertThrows(BusinessException.class, () -> rewardService.create(request("10")));

            assertTrue(ex.getMessage().contains("不能给自己打赏"));
            verify(rewardMapper, never()).insert(any());
        }
    }

    @Test
    @DisplayName("打赏：金额超过两位小数被拒绝")
    void createRejectsTooManyDecimals() {
        try (MockedStatic<SecurityUtils> utils = Mockito.mockStatic(SecurityUtils.class)) {
            utils.when(SecurityUtils::currentUserId).thenReturn(USER_ID);
            when(userMapper.selectByRole("blogger")).thenReturn(blogger(2L));

            assertThrows(BusinessException.class, () -> rewardService.create(request("1.999")));
            verify(rewardMapper, never()).insert(any());
        }
    }

    @Test
    @DisplayName("打赏：站点没有博主账号时提示不可打赏")
    void createFailsWhenNoBlogger() {
        try (MockedStatic<SecurityUtils> utils = Mockito.mockStatic(SecurityUtils.class)) {
            utils.when(SecurityUtils::currentUserId).thenReturn(USER_ID);
            when(userMapper.selectByRole("blogger")).thenReturn(null);

            assertThrows(BusinessException.class, () -> rewardService.create(request("5")));
        }
    }

    @Test
    @DisplayName("打赏列表：普通用户只看到自己打赏的记录")
    void pageForUserFiltersByUserId() {
        try (MockedStatic<SecurityUtils> utils = Mockito.mockStatic(SecurityUtils.class)) {
            utils.when(SecurityUtils::currentUser).thenReturn(new LoginUser(USER_ID, "user01", "小夏", "user",
                    List.of("user"), List.of()));
            when(rewardMapper.selectPage(USER_ID, null, 0, 10)).thenReturn(List.of(reward(USER_ID)));
            when(rewardMapper.countPage(USER_ID, null)).thenReturn(1);
            when(userMapper.selectById(USER_ID)).thenReturn(blogger(USER_ID));

            PageResult<RewardVO> result = rewardService.page(new RewardQuery());

            assertEquals(1, result.getTotal());
        }
    }

    @Test
    @DisplayName("打赏列表：博主只看到自己收到的记录，管理员看全站")
    void pageRoleScoping() {
        try (MockedStatic<SecurityUtils> utils = Mockito.mockStatic(SecurityUtils.class)) {
            utils.when(SecurityUtils::currentUser).thenReturn(new LoginUser(2L, "blogger01", "听雨", "blogger",
                    List.of("blogger"), List.of()));
            when(rewardMapper.selectPage(null, 2L, 0, 10)).thenReturn(List.of(reward(USER_ID)));
            when(rewardMapper.countPage(null, 2L)).thenReturn(1);

            assertEquals(1, rewardService.page(new RewardQuery()).getTotal());

            utils.when(SecurityUtils::currentUser).thenReturn(new LoginUser(3L, "admin01", "管理员", "admin",
                    List.of("admin"), List.of()));
            when(rewardMapper.selectPage(isNull(), isNull(), org.mockito.ArgumentMatchers.eq(0),
                    org.mockito.ArgumentMatchers.eq(10))).thenReturn(List.of());
            when(rewardMapper.countPage(isNull(), isNull())).thenReturn(0);

            assertEquals(0, rewardService.page(new RewardQuery()).getTotal());
        }
    }

    @Test
    @DisplayName("打赏总额：没有记录时返回 0 而不是 null")
    void totalReturnsZeroWhenEmpty() {
        when(userMapper.selectByRole("blogger")).thenReturn(blogger(2L));
        when(rewardMapper.sumAmountByBlogger(2L)).thenReturn(null);

        assertEquals(0, rewardService.totalAmount().compareTo(BigDecimal.ZERO));
    }

    private Reward reward(Long userId) {
        Reward reward = new Reward();
        reward.setId(1L);
        reward.setUserId(userId);
        reward.setBloggerId(2L);
        reward.setAmount(new BigDecimal("9.90"));
        return reward;
    }
}