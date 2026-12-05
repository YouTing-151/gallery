package com.gallery.gallerybackend.mapper;

import com.gallery.gallerybackend.entity.AuditLog;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 审计日志数据访问
 */
public interface AuditLogMapper {

    int insert(AuditLog log);

    List<AuditLog> selectPage(@Param("module") String module,
                              @Param("account") String account,
                              @Param("offset") int offset,
                              @Param("size") int size);

    int countPage(@Param("module") String module,
                  @Param("account") String account);
}
