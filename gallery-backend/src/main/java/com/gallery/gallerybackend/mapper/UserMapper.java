package com.gallery.gallerybackend.mapper;

import com.gallery.gallerybackend.entity.User;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户表 Mapper
 */
public interface UserMapper {

    /**
     * 按登录账号查询用户
     */
    User selectByAccount(@Param("account") String account);

    /**
     * 按主键查询用户
     */
    User selectById(@Param("id") Long id);

    /**
     * 按角色查询用户（单博主站点取唯一博主账号）
     */
    User selectByRole(@Param("role") String role);

    /**
     * 锁定角色行，串行化同一角色的身份编号生成（需在事务内调用）
     */
    int lockRoleRow(@Param("role") String role);

    /**
     * 查询某个身份前缀下已使用的身份编号，用于按身份顺序生成下一个编号
     */
    List<String> selectUserCodesByPrefix(@Param("prefix") String prefix);

    /**
     * 分页查询用户（账号/昵称关键词、角色、状态筛选）
     */
    List<User> selectPage(@Param("keyword") String keyword,
                          @Param("role") String role,
                          @Param("status") Integer status,
                          @Param("offset") int offset,
                          @Param("size") int size);

    /**
     * 统计符合条件的用户总数
     */
    int countPage(@Param("keyword") String keyword,
                  @Param("role") String role,
                  @Param("status") Integer status);

    /**
     * 新增用户
     */
    int insert(User user);

    /**
     * 更新用户基本信息（昵称、头像、状态、主角色）
     */
    int update(User user);

    /**
     * 修改用户身份编号
     */
    int updateUserCode(@Param("id") Long id, @Param("userCode") String userCode);

    /**
     * 修改用户状态（禁用/启用）
     */
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    /**
     * 重置登录密码（传入已加密的密码）
     */
    int countByRole(@Param("role") String role);

    /**
     * 重置登录密码（传入已加密的密码）
     */
    int updatePassword(@Param("id") Long id, @Param("password") String password);

    /**
     * 删除用户
     */
    int deleteById(@Param("id") Long id);

    /**
     * 发起私信时搜索普通用户（昵称/账号关键词，排除自己）
     */
    List<com.gallery.gallerybackend.dto.UserBriefVO> searchBrief(@Param("keyword") String keyword,
                                                                  @Param("excludeId") Long excludeId,
                                                                  @Param("limit") int limit);
}
