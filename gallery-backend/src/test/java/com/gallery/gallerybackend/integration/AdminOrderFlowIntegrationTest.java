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

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 管理端与交易链路集成测试：
 * 用户管理、分配角色后权限即时生效（验证缓存主动失效）、下单扣库存与订单回查。
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AdminOrderFlowIntegrationTest {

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
    @DisplayName("管理员分页查询用户：200 且能查到账号")
    void adminListsUsers() throws Exception {
        String token = login("it_admin", "admin");

        mockMvc.perform(get("/api/admin/users?page=1&size=10")
                        .header(AUTH_HEADER, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.list[*].account", hasItem("it_visitor01")));
    }

    @Test
    @DisplayName("管理员新增用户后，新账号可直接登录")
    void adminCreatesUserWhoCanLogin() throws Exception {
        String token = login("it_admin", "admin");
        String body = objectMapper.writeValueAsString(Map.of(
                "account", "it_new01",
                "password", "abc123",
                "nickname", "新建测试账号",
                "roleCodes", List.of("user")));

        mockMvc.perform(post("/api/admin/users")
                        .header(AUTH_HEADER, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isNumber());

        String newToken = login("it_new01", "user");
        mockMvc.perform(get("/api/auth/me").header(AUTH_HEADER, "Bearer " + newToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nickname").value("新建测试账号"));
    }

    @Test
    @DisplayName("分配角色后权限即时生效：同一 Token 从 403 变为可访问新角色权限")
    void assignRoleTakesEffectImmediately() throws Exception {
        String adminToken = login("it_admin", "admin");
        String bloggerToken = login("it_blogger", "blogger");
        // 1. 先造一个 user 角色的账号
        String createBody = objectMapper.writeValueAsString(Map.of(
                "account", "it_role01",
                "password", "abc123",
                "nickname", "角色变更账号",
                "roleCodes", List.of("user")));
        MvcResult created = mockMvc.perform(post("/api/admin/users")
                        .header(AUTH_HEADER, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isOk())
                .andReturn();
        long userId = objectMapper.readTree(created.getResponse().getContentAsString())
                .path("data").asLong();

        // 2. 用 user 身份登录，此时没有 goods:create，新增商品应被拒
        String userToken = login("it_role01", "user");
        mockMvc.perform(post("/api/goods")
                        .header(AUTH_HEADER, "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(goodsBody("角色变更前商品")))
                .andExpect(status().isForbidden());

        // 3. 由博主把该访客改为客服角色（管理员只能管理访客账号，不能分配角色；服务端主动失效授权缓存）
        mockMvc.perform(put("/api/admin/users/" + userId + "/roles")
                        .header(AUTH_HEADER, "Bearer " + bloggerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("roleCodes", List.of("service")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        // 4. 同一个 Token 再查权限，客服的 goods:update 已经即时生效
        mockMvc.perform(get("/api/auth/me")
                        .header(AUTH_HEADER, "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.permissions", hasItem("goods:update")));
    }

    @Test
    @DisplayName("下单链路：加地址 -> 下单扣库存 -> 订单列表可回查")
    void placeOrderDeductsStockAndAppearsInList() throws Exception {
        String bloggerToken = login("it_blogger", "blogger");
        String visitorToken = login("it_visitor01", "user");

        // 1. 博主上架一件库存 20 的商品
        MvcResult created = mockMvc.perform(post("/api/goods")
                        .header(AUTH_HEADER, "Bearer " + bloggerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(goodsBody("下单测试商品")))
                .andExpect(status().isOk())
                .andReturn();
        long goodsId = objectMapper.readTree(created.getResponse().getContentAsString())
                .path("data").asLong();

        // 2. 访客新增收货地址（下单时只能用本人的地址）
        String addressBody = objectMapper.writeValueAsString(Map.of(
                "receiver", "收件人甲",
                "phone", "13800000001",
                "detailAddress", "浙江省温州市瓯海区某街道 1 号",
                "isDefault", 1));
        MvcResult addressResult = mockMvc.perform(post("/api/addresses")
                        .header(AUTH_HEADER, "Bearer " + visitorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addressBody))
                .andExpect(status().isOk())
                .andReturn();
        long addressId = objectMapper.readTree(addressResult.getResponse().getContentAsString())
                .path("data").asLong();

        // 3. 下单 2 件
        String orderBody = objectMapper.writeValueAsString(Map.of(
                "goodsId", goodsId,
                "quantity", 2,
                "addressId", addressId));
        mockMvc.perform(post("/api/orders")
                        .header(AUTH_HEADER, "Bearer " + visitorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isNumber());

        // 4. 库存从 20 扣到 18
        mockMvc.perform(get("/api/goods/" + goodsId)
                        .header(AUTH_HEADER, "Bearer " + bloggerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stock").value(18));

        // 5. 订单列表能查到刚下的单
        mockMvc.perform(get("/api/orders?page=1&size=10")
                        .header(AUTH_HEADER, "Bearer " + visitorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.list[*].goodsName", hasItem("下单测试商品")));
    }

    private String goodsBody(String name) throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "name", name,
                "price", 5.00,
                "stock", 20));
    }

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
