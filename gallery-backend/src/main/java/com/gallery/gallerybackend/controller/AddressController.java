package com.gallery.gallerybackend.controller;

import com.gallery.gallerybackend.common.Result;
import com.gallery.gallerybackend.dto.AddressRequest;
import com.gallery.gallerybackend.dto.AddressVO;
import com.gallery.gallerybackend.service.AddressService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 收货地址接口（每个用户只能操作自己的地址）
 */
@RestController
@RequestMapping("/api/addresses")
public class AddressController {

    private final AddressService addressService;

    public AddressController(AddressService addressService) {
        this.addressService = addressService;
    }

    @GetMapping
    @PreAuthorize("@perm.has('address:list')")
    public Result<List<AddressVO>> list() {
        return Result.success(addressService.listMine());
    }

    @PostMapping
    @PreAuthorize("@perm.has('address:create')")
    public Result<Long> create(@Valid @RequestBody AddressRequest request) {
        return Result.success(addressService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@perm.has('address:update')")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody AddressRequest request) {
        addressService.update(id, request);
        return Result.success();
    }

    @PutMapping("/{id}/default")
    @PreAuthorize("@perm.has('address:update')")
    public Result<Void> setDefault(@PathVariable Long id) {
        addressService.setDefault(id);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@perm.has('address:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        addressService.delete(id);
        return Result.success();
    }
}