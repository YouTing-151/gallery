package com.gallery.gallerybackend.dto;

import lombok.Data;

/**
 * 举报列表查询条件
 */
@Data
public class ReportQuery {

    /** pending / resolved / rejected，空为全部 */
    private String status;

    /** comment / user，空为全部 */
    private String targetType;

    private int page = 1;

    private int size = 10;
}