package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.dto.ConversationVO;
import com.gallery.gallerybackend.dto.MessageVO;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.dto.UserBriefVO;

import java.util.List;

/**
 * 消息业务：售后咨询（用户 ↔ 客服/博主）+ 用户之间的私信
 */
public interface MessageService {

    /** 我参与的会话列表（私信 + 我咨询的售后） */
    List<ConversationVO> myConversations();

    /** 联系客服：获取或创建当前用户的售后咨询会话，返回会话ID */
    Long startService();

    /** 发起（或打开已有的）与某位用户的私信会话，返回会话ID */
    Long startPrivate(Long targetUserId);

    /** 主页「私信博主」：直接获取或创建与博主的私信会话 */
    Long startWithBlogger();

    /** 查看某个会话的消息，已读状态自动更新；博主可只读查看用户私信 */
    PageResult<MessageVO> pageMessages(Long conversationId, int page, int size);

    /** 发送消息：私信双方或售后会话的当事人/客服可发，博主只读查看私信时不能发 */
    Long send(Long conversationId, String content);

    /** 后台：所有用户的售后咨询会话（客服 / 博主 / 管理员） */
    PageResult<ConversationVO> staffServicePage(int page, int size);

    /** 后台：所有用户之间的私信会话（博主 / 有 message:private 权限） */
    PageResult<ConversationVO> staffPrivatePage(int page, int size);

    /** 发起私信时搜索可联系的普通用户 */
    List<UserBriefVO> searchUsers(String keyword);
}