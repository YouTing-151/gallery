package com.gallery.gallerybackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 站点通知发布请求
 */
@Data
public class NoticeRequest {

    @NotBlank(message = "通知标题不能为空")
    @Size(min = 2, max = 100, message = "标题长度需在 2-100 位之间")
    private String title;

    @NotBlank(message = "通知内容不能为空")
    @Size(min = 2, max = 2000, message = "内容长度需在 2-2000 位之间")
    private String content;
}