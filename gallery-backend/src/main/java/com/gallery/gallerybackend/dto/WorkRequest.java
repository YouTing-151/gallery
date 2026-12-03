package com.gallery.gallerybackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 作品新增 / 修改请求
 */
@Data
public class WorkRequest {

    /** 所属合集ID，可为空表示未归类 */
    private Long collectionId;

    @NotBlank(message = "作品标题不能为空")
    @Size(min = 2, max = 100, message = "标题长度需在 2-100 位之间")
    private String title;

    @Size(max = 5000, message = "作品简介不超过 5000 字")
    private String content;

    @NotBlank(message = "作品类型不能为空")
    @Pattern(regexp = "image|video|audio", message = "作品类型只能是 image、video 或 audio")
    private String type;

    @Size(max = 255, message = "封面地址过长")
    private String coverUrl;

    @Size(max = 255, message = "资源地址过长")
    private String resourceUrl;
}
