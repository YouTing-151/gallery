package com.gallery.gallerybackend.controller;

import com.gallery.gallerybackend.common.Result;
import com.gallery.gallerybackend.dto.ConversationVO;
import com.gallery.gallerybackend.dto.MessageSendRequest;
import com.gallery.gallerybackend.dto.MessageVO;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.dto.PrivateConversationRequest;
import com.gallery.gallerybackend.dto.UserBriefVO;
import com.gallery.gallerybackend.service.MessageService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 消息接口：售后咨询（用户联系客服/博主）+ 用户私信 + 后台查看会话
 */
@RestController
@RequestMapping("/api")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    /** 我的会话列表（私信 + 我发起的售后咨询） */
    @GetMapping("/messages/conversations")
    public Result<List<ConversationVO>> myConversations() {
        return Result.success(messageService.myConversations());
    }

    /** 联系客服：获取或创建我的售后咨询会话 */
    @PostMapping("/messages/service/start")
    public Result<Long> startService() {
        return Result.success(messageService.startService());
    }

    /** 发起私信：获取或创建与某位用户的私信会话 */
    @PostMapping("/messages/conversations/private")
    public Result<Long> startPrivate(@Valid @RequestBody PrivateConversationRequest request) {
        return Result.success(messageService.startPrivate(request.getUserId()));
    }

    /** 主页「私信博主」：不需要知道博主ID，直接获取或创建与博主的私信会话 */
    @PostMapping("/messages/conversations/blogger")
    public Result<Long> startWithBlogger() {
        return Result.success(messageService.startWithBlogger());
    }

    /** 查看会话消息 */
    @GetMapping("/messages/conversations/{id:\\d+}/messages")
    public Result<PageResult<MessageVO>> messages(@PathVariable Long id,
                                                  @RequestParam(defaultValue = "1") int page,
                                                  @RequestParam(defaultValue = "100") int size) {
        return Result.success(messageService.pageMessages(id, page, size));
    }

    /** 发送消息 */
    @PostMapping("/messages/conversations/{id:\\d+}/messages")
    public Result<Long> send(@PathVariable Long id, @Valid @RequestBody MessageSendRequest request) {
        return Result.success(messageService.send(id, request.getContent()));
    }

    /** 搜索可私信的用户（普通用户 + 博主） */
    @GetMapping("/messages/users")
    public Result<List<UserBriefVO>> searchUsers(@RequestParam(required = false) String keyword) {
        return Result.success(messageService.searchUsers(keyword));
    }

    /** 后台：所有用户的售后咨询会话（客服 / 博主 / 管理员） */
    @GetMapping("/admin/conversations/service")
    @PreAuthorize("@perm.has('message:service')")
    public Result<PageResult<ConversationVO>> staffService(@RequestParam(defaultValue = "1") int page,
                                                           @RequestParam(defaultValue = "20") int size) {
        return Result.success(messageService.staffServicePage(page, size));
    }

    /** 后台：所有用户之间的私信会话（博主 / 有 message:private 权限） */
    @GetMapping("/admin/conversations/private")
    @PreAuthorize("@perm.has('message:private')")
    public Result<PageResult<ConversationVO>> staffPrivate(@RequestParam(defaultValue = "1") int page,
                                                           @RequestParam(defaultValue = "20") int size) {
        return Result.success(messageService.staffPrivatePage(page, size));
    }
}