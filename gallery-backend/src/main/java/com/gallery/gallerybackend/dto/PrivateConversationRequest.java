package com.gallery.gallerybackend.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 发起私信请求：对方的用户ID
 */
@Data
public class PrivateConversationRequest {

    @NotNull(message = "请选择要私信的用户")
    private Long userId;
}