package com.gallery.gallerybackend.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gallery.gallerybackend.entity.Role;
import com.gallery.gallerybackend.entity.User;
import com.gallery.gallerybackend.entity.UserRole;
import com.gallery.gallerybackend.mapper.RoleMapper;
import com.gallery.gallerybackend.mapper.UserMapper;
import com.gallery.gallerybackend.mapper.UserRoleMapper;
import com.gallery.gallerybackend.util.PasswordUtil;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 全链路集成测试：真实 Spring 上下文 + H2 内存库 + 完整 Security 过滤器链。
 *
 * <p>覆盖：未登录 401 -> 注册 -> 登录签发 JWT -> 携带 Token 访问 -> 权限不足 403
 * -> 业务写入与回查 -> 参数校验 400 -> 退出登录后旧 Token 立即失效。</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class FullChainIntegrationTest {

    private static final String AUTH_HEADER = "Authorization";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private RoleMapper roleMapper;

    @Autowired
    private UserRoleMapper userRoleMapper;

    @BeforeAll
    void seedAccounts() {
        createAccount("it_blogger", "blogger", "IT10001", "集成测试博主");
        createAccount("it_admin", "admin", "IT10002", "集成测试管理员");
        createAccount("it_visitor01", "user", "IT10003", "集成测试访客");
    }

    @Test
    @DisplayName("未携带 Token 访问受保护接口：401 + 统一返回体")
    void unauthenticatedRequestReturns401() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("全链路：注册 -> 登录 -> 带 Token 查询当前用户与权限清单")
    void registerThenLoginThenQueryMe() throws Exception {
        String registerBody = objectMapper.writeValueAsString(Map.of(
                "account", "it_reg01",
                "password", "abc123",
                "nickname", "集成注册用户"));
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isNumber());

        String token = login("it_reg01", "user");

        mockMvc.perform(get("/api/auth/me").header(AUTH_HEADER, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.account").value("it_reg01"))
                .andExpect(jsonPath("$.data.nickname").value("集成注册用户"))
                .andExpect(jsonPath("$.data.permissions", hasItem("work:list")));
    }

    @Test
    @DisplayName("普通用户访问管理员接口：403（后端强制鉴权，绕过前端也会被拦）")
    void normalUserIsForbiddenOnAdminApi() throws Exception {
        String token = login("it_visitor01", "user");

        mockMvc.perform(get("/api/admin/users?page=1&size=5")
                        .header(AUTH_HEADER, "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    @DisplayName("有权限写入：博主新增商品后商品列表能回查到")
    void bloggerCreatesGoodsThenListsIt() throws Exception {
        String token = login("it_blogger", "blogger");

        String goodsBody = objectMapper.writeValueAsString(Map.of(
                "name", "集成测试商品",
                "price", 19.90,
                "stock", 10));
        mockMvc.perform(post("/api/goods")
                        .header(AUTH_HEADER, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(goodsBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isNumber());

        mockMvc.perform(get("/api/goods?page=1&size=10&keyword=集成测试商品")
                        .header(AUTH_HEADER, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.list[*].name", hasItem("集成测试商品")));
    }

    @Test
    @DisplayName("参数校验失败：价格小于 0.01 直接 400，不落库")
    void invalidGoodsReturns400() throws Exception {
        String token = login("it_blogger", "blogger");

        String goodsBody = objectMapper.writeValueAsString(Map.of(
                "name", "非法商品",
                "price", 0,
                "stock", 0));
        mockMvc.perform(post("/api/goods")
                        .header(AUTH_HEADER, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(goodsBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    @DisplayName("退出登录后旧 Token 立即失效：再次访问返回 401")
    void logoutInvalidatesToken() throws Exception {
        String token = login("it_visitor01", "user");

        mockMvc.perform(post("/api/auth/logout").header(AUTH_HEADER, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(get("/api/auth/me").header(AUTH_HEADER, "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    /**
     * 走真实登录接口拿 Token，顺带覆盖密码校验与身份一致性校验
     */
    private String login(String account, String role) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "account", account,
                "password", "abc123",
                "role", role));
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.path("data").path("token").asText();
    }

    /**
     * 直接落库造测试账号：密码统一 abc123，并绑定对应角色
     */
    private void createAccount(String account, String roleCode, String userCode, String nickname) {
        if (userMapper.selectByAccount(account) != null) {
            return;
        }
        User user = new User();
        user.setAccount(account);
        user.setPassword(PasswordUtil.encode("abc123"));
        user.setNickname(nickname);
        user.setUserCode(userCode);
        user.setRole(roleCode);
        user.setStatus(1);
        userMapper.insert(user);

        Role role = roleMapper.selectByCode(roleCode);
        userRoleMapper.insert(new UserRole(user.getId(), role.getId()));
    }
}
