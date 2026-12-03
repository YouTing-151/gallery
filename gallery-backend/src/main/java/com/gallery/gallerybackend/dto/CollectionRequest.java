package com.gallery.gallerybackend.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 合集新增 / 修改请求
 */
@Data
public class CollectionRequest {

    @NotBlank(message = "合集名称不能为空")
    @Size(min = 2, max = 100, message = "合集名称长度需在 2-100 位之间")
    private String name;

    /** 父合集ID，0 为一级合集 */
    @Min(value = 0, message = "父合集ID不能为负数")
    private Long parentId = 0L;

    /** 排序号，越小越靠前 */
    @Min(value = 0, message = "排序号不能为负数")
    private Integer sort = 0;
}
