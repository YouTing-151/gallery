package com.gallery.gallerybackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 发送消息请求
 */
@Data
public class MessageSendRequest {

    @NotBlank(message = "消息内容不能为空")
    @Size(max = 500, message = "消息内容不超过 500 字")
    private String content;
}