package com.gallery.gallerybackend.controller;

import com.gallery.gallerybackend.common.Result;
import com.gallery.gallerybackend.dto.CollectionRequest;
import com.gallery.gallerybackend.dto.CollectionVO;
import com.gallery.gallerybackend.service.AlbumService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 合集接口：默认返回树形结构，tree=false 时返回扁平列表
 */
@RestController
@RequestMapping("/api/collections")
public class CollectionController {

    private final AlbumService albumService;

    public CollectionController(AlbumService albumService) {
        this.albumService = albumService;
    }

    @GetMapping
    @PreAuthorize("@perm.has('collection:list')")
    public Result<List<CollectionVO>> list(@RequestParam(defaultValue = "true") boolean tree) {
        return Result.success(tree ? albumService.tree() : albumService.list());
    }

    @PostMapping
    @PreAuthorize("@perm.has('collection:create')")
    public Result<Long> create(@Valid @RequestBody CollectionRequest request) {
        return Result.success(albumService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@perm.has('collection:update')")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody CollectionRequest request) {
        albumService.update(id, request);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@perm.has('collection:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        albumService.delete(id);
        return Result.success();
    }
}
