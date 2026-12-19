package com.gallery.gallerybackend.controller;

import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.common.GlobalExceptionHandler;
import com.gallery.gallerybackend.common.ResultCode;
import com.gallery.gallerybackend.config.CaptchaProperties;
import com.gallery.gallerybackend.dto.CaptchaVO;
import com.gallery.gallerybackend.dto.CurrentUserVO;
import com.gallery.gallerybackend.dto.LoginResponse;
import com.gallery.gallerybackend.service.CaptchaService;
import com.gallery.gallerybackend.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 接口层（Controller）测试：参数校验、统一返回结构、异常转译
 */
@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private UserService userService;

    @Mock
    private CaptchaService captchaService;

    @Mock
    private com.gallery.gallerybackend.service.FileStorageService fileStorageService;

    private CaptchaProperties captchaProperties;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        captchaProperties = new CaptchaProperties();
        // 接口测试默认关闭验证码，避免每个用例都要先取一张图
        captchaProperties.setEnabled(false);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(userService, captchaService, captchaProperties, fileStorageService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    @DisplayName("登录接口返回统一结构与 Token")
    void loginReturnsToken() throws Exception {
        LoginResponse response = new LoginResponse(1L, "blogger01", "听雨", "BG10001", "blogger",
                null, "mock-token", List.of("blogger"), List.of("auth:me"));
        when(userService.login(any())).thenReturn(response);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"account\":\"blogger01\",\"password\":\"123456\",\"role\":\"blogger\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.token").value("mock-token"));
    }

    @Test
    @DisplayName("注册接口：账号格式非法被参数校验拦截")
    void registerInvalidAccount() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"account\":\"a\",\"password\":\"123456\",\"nickname\":\"新用户\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    @DisplayName("注册接口：密码不含字母被拦截")
    void registerWeakPassword() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"account\":\"newuser\",\"password\":\"123456\",\"nickname\":\"新用户\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    @DisplayName("当前用户接口返回权限清单")
    void meReturnsPermissions() throws Exception {
        CurrentUserVO vo = new CurrentUserVO();
        vo.setId(1L);
        vo.setAccount("blogger01");
        vo.setPermissions(List.of("auth:me", "work:create"));
        when(userService.currentUser()).thenReturn(vo);

        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.permissions[1]").value("work:create"));
    }

    @Test
    @DisplayName("退出登录：携带 Bearer Token 时调用服务端注销")
    void logoutCallsService() throws Exception {
        mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer mock-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        verify(userService).logout(anyString());
    }

    @Test
    @DisplayName("业务异常被全局处理器转成统一结构")
    void businessExceptionHandled() throws Exception {
        when(userService.currentUser()).thenThrow(new BusinessException(ResultCode.UNAUTHORIZED));

        mockMvc.perform(get("/api/auth/me"))
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("验证码接口返回编号、图片与有效期")
    void captchaReturnsImage() throws Exception {
        when(captchaService.generate())
                .thenReturn(new CaptchaVO("cid123", "data:image/png;base64,AAAA", 120));

        mockMvc.perform(get("/api/auth/captcha"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.captchaId").value("cid123"))
                .andExpect(jsonPath("$.data.expireSeconds").value(120));
    }

    @Test
    @DisplayName("开启验证码后，答案错误直接 400，不进入登录业务")
    void loginRejectedWhenCaptchaWrong() throws Exception {
        captchaProperties.setEnabled(true);
        when(captchaService.verify("cid123", "7")).thenReturn(false);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"account\":\"blogger01\",\"password\":\"123456\",\"role\":\"blogger\","
                                + "\"captchaId\":\"cid123\",\"captchaCode\":\"7\"}"))
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("验证码错误或已过期，请刷新后重试"));
        verify(userService, org.mockito.Mockito.never()).login(any());
    }

    @Test
    @DisplayName("开启验证码后，答案正确才进入登录业务")
    void loginPassesWhenCaptchaCorrect() throws Exception {
        captchaProperties.setEnabled(true);
        when(captchaService.verify("cid123", "7")).thenReturn(true);
        LoginResponse response = new LoginResponse(1L, "blogger01", "听雨", "BG10001", "blogger",
                null, "mock-token", List.of("blogger"), List.of("auth:me"));
        when(userService.login(any())).thenReturn(response);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"account\":\"blogger01\",\"password\":\"123456\",\"role\":\"blogger\","
                                + "\"captchaId\":\"cid123\",\"captchaCode\":\"7\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").value("mock-token"));
    }
}
