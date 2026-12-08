package com.gallery.gallerybackend.controller;

import com.gallery.gallerybackend.cache.UserAuthorityCache;
import com.gallery.gallerybackend.common.GlobalExceptionHandler;
import com.gallery.gallerybackend.service.TokenBlacklistStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 健康检查接口测试：返回 UP 与当前的存储模式，供容器探活
 */
@ExtendWith(MockitoExtension.class)
class HealthControllerTest {

    @Mock
    private TokenBlacklistStore tokenBlacklistStore;

    @Mock
    private UserAuthorityCache userAuthorityCache;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        HealthController controller = new HealthController(tokenBlacklistStore, userAuthorityCache);
        ReflectionTestUtils.setField(controller, "appName", "gallery-backend");
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("健康检查：返回 UP 并带出黑名单/缓存模式")
    void healthReturnsUp() throws Exception {
        when(tokenBlacklistStore.mode()).thenReturn("redis");
        when(userAuthorityCache.mode()).thenReturn("redis");

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value("UP"))
                .andExpect(jsonPath("$.data.app").value("gallery-backend"))
                .andExpect(jsonPath("$.data.tokenBlacklist").value("redis"))
                .andExpect(jsonPath("$.data.authorityCache").value("redis"));
    }
}
