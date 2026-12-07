package com.gallery.gallerybackend.common.audit;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记需要写审计日志的接口：谁在何时改了哪个模块的什么数据
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Audit {

    /** 业务模块，如「用户管理」 */
    String module();

    /** 操作描述，如「新增用户」 */
    String action();
}
