package com.gallery.gallerybackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 提交举报请求
 */
@Data
public class ReportRequest {

    /** 被举报对象类型：comment / user */
    @NotBlank(message = "举报类型不能为空")
    private String targetType;

    @NotNull(message = "被举报对象不能为空")
    private Long targetId;

    @NotBlank(message = "请选择举报原因")
    @Size(max = 50, message = "举报原因不超过 50 字")
    private String reason;

    @Size(max = 500, message = "补充说明不超过 500 字")
    private String detail;
}