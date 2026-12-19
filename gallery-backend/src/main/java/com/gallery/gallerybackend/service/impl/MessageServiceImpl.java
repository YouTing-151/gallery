package com.gallery.gallerybackend.service.impl;

import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.common.ResultCode;
import com.gallery.gallerybackend.dto.ConversationVO;
import com.gallery.gallerybackend.dto.MessageVO;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.dto.UserBriefVO;
import com.gallery.gallerybackend.entity.Conversation;
import com.gallery.gallerybackend.entity.Message;
import com.gallery.gallerybackend.entity.User;
import com.gallery.gallerybackend.mapper.ConversationMapper;
import com.gallery.gallerybackend.mapper.MessageMapper;
import com.gallery.gallerybackend.mapper.UserMapper;
import com.gallery.gallerybackend.security.LoginUser;
import com.gallery.gallerybackend.security.SecurityUtils;
import com.gallery.gallerybackend.service.MessageService;
import com.gallery.gallerybackend.service.NotificationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 消息业务实现
 */
@Service
public class MessageServiceImpl implements MessageService {

    private static final String TYPE_SERVICE = "service";

    private static final String TYPE_PRIVATE = "private";

    private static final String PERM_SERVICE = "message:service";

    private static final String PERM_PRIVATE = "message:private";

    private static final int MAX_CONTENT = 500;

    private final ConversationMapper conversationMapper;

    private final MessageMapper messageMapper;

    private final UserMapper userMapper;

    private final NotificationService notificationService;

    public MessageServiceImpl(ConversationMapper conversationMapper, MessageMapper messageMapper,
                              UserMapper userMapper, NotificationService notificationService) {
        this.conversationMapper = conversationMapper;
        this.messageMapper = messageMapper;
        this.userMapper = userMapper;
        this.notificationService = notificationService;
    }

    @Override
    public List<ConversationVO> myConversations() {
        return conversationMapper.selectMine(SecurityUtils.currentUserId());
    }

    @Override
    @Transactional
    public Long startService() {
        Long userId = SecurityUtils.currentUserId();
        Conversation conv = conversationMapper.selectByPair(TYPE_SERVICE, userId, 0L);
        if (conv == null) {
            conv = new Conversation();
            conv.setType(TYPE_SERVICE);
            conv.setUserAId(userId);
            conv.setUserBId(0L);
            conv.setLastTime(LocalDateTime.now());
            conversationMapper.insert(conv);
        }
        return conv.getId();
    }

    @Override
    @Transactional
    public Long startWithBlogger() {
        User blogger = userMapper.selectByRole("blogger");
        if (blogger == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "博主账号不存在");
        }
        return startPrivate(blogger.getId());
    }

    @Override
    @Transactional
    public Long startPrivate(Long targetUserId) {
        Long userId = SecurityUtils.currentUserId();
        if (targetUserId == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "请选择要私信的用户");
        }
        if (userId.equals(targetUserId)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "不能给自己发私信");
        }
        LoginUser me = SecurityUtils.currentUser();
        boolean canStart = hasPerm(me, PERM_PRIVATE)
                || (me.getRoles() != null && me.getRoles().stream().anyMatch(r -> "user".equals(r) || "blogger".equals(r)));
        if (!canStart) {
            // 只有普通用户和博主可以发起私信；管理员/客服走客服中心
            throw new BusinessException(ResultCode.FORBIDDEN, "当前身份不能发起私信，请通过客服中心联系");
        }
        User target = userMapper.selectById(targetUserId);
        if (target == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "该用户不存在");
        }
        if (!"user".equals(target.getRole()) && !"blogger".equals(target.getRole())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "只能给用户或博主发私信");
        }
        // 私信统一按（小ID, 大ID）存放，保证 A 发给 B 与 B 发给 A 命中同一个会话
        Long a = Math.min(userId, targetUserId);
        Long b = Math.max(userId, targetUserId);
        Conversation conv = conversationMapper.selectByPair(TYPE_PRIVATE, a, b);
        if (conv == null) {
            conv = new Conversation();
            conv.setType(TYPE_PRIVATE);
            conv.setUserAId(a);
            conv.setUserBId(b);
            conv.setLastTime(LocalDateTime.now());
            conversationMapper.insert(conv);
        }
        return conv.getId();
    }

    @Override
    @Transactional
    public PageResult<MessageVO> pageMessages(Long conversationId, int page, int size) {
        Conversation conv = requireConversation(conversationId);
        LoginUser me = SecurityUtils.currentUser();
        Long uid = me.getUserId();
        boolean participant = isParticipant(conv, uid);
        boolean canRead = participant
                || (TYPE_SERVICE.equals(conv.getType()) && hasPerm(me, PERM_SERVICE))
                || (TYPE_PRIVATE.equals(conv.getType()) && hasPerm(me, PERM_PRIVATE));
        if (!canRead) {
            throw new BusinessException(ResultCode.FORBIDDEN, "没有权限查看该会话");
        }
        // 只有会话当事人（私信双方 / 售后咨询用户）才更新已读；博主只读查看私信不改已读状态
        if (participant) {
            messageMapper.markRead(conversationId, uid);
        }
        int pageNo = Math.max(page, 1);
        int pageSize = size <= 0 ? 50 : Math.min(size, 200);
        List<MessageVO> list = messageMapper.selectByConversation(conversationId, uid,
                (pageNo - 1) * pageSize, pageSize);
        int total = messageMapper.countByConversation(conversationId);
        return PageResult.of(list, total, pageNo, pageSize);
    }

    @Override
    @Transactional
    public Long send(Long conversationId, String content) {
        String text = content == null ? "" : content.trim();
        if (text.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "消息内容不能为空");
        }
        if (text.length() > MAX_CONTENT) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "消息内容不超过 500 字");
        }
        Conversation conv = requireConversation(conversationId);
        LoginUser me = SecurityUtils.currentUser();
        Long uid = me.getUserId();
        boolean allowed = isParticipant(conv, uid)
                || (TYPE_SERVICE.equals(conv.getType()) && hasPerm(me, PERM_SERVICE));
        if (!allowed) {
            throw new BusinessException(ResultCode.FORBIDDEN, "没有权限在该会话中发送消息");
        }
        Message message = new Message();
        message.setConversationId(conversationId);
        message.setFromUserId(uid);
        message.setContent(text);
        messageMapper.insert(message);
        conversationMapper.touch(conversationId, text, LocalDateTime.now());
        notifyReceiver(conv, uid, text);
        return message.getId();
    }

    /** 新消息站内通知：私信通知对方；客服咨询通知有客服权限的工作人员，客服回复则通知咨询用户 */
    private void notifyReceiver(Conversation conv, Long senderId, String text) {
        String preview = text.length() > 60 ? text.substring(0, 60) + "…" : text;
        if (TYPE_SERVICE.equals(conv.getType())) {
            if (senderId.equals(conv.getUserAId())) {
                notificationService.notifyPermission(PERM_SERVICE, senderId, "message",
                        "新的客服咨询", "收到一条新的售后咨询：" + preview, "/service");
            } else {
                notificationService.notify(conv.getUserAId(), "message",
                        "客服回复了你的咨询", preview, "/service");
            }
            return;
        }
        if (TYPE_PRIVATE.equals(conv.getType())) {
            Long receiverId = senderId.equals(conv.getUserAId()) ? conv.getUserBId() : conv.getUserAId();
            if (receiverId != null && !receiverId.equals(senderId)) {
                notificationService.notify(receiverId, "message",
                        "收到新的私信", preview, "/messages?conv=" + conv.getId());
            }
        }
    }

    @Override
    public PageResult<ConversationVO> staffServicePage(int page, int size) {
        int pageNo = Math.max(page, 1);
        int pageSize = size <= 0 ? 20 : Math.min(size, 100);
        List<ConversationVO> list = conversationMapper.selectServicePage(SecurityUtils.currentUserId(),
                (pageNo - 1) * pageSize, pageSize);
        int total = conversationMapper.countService();
        return PageResult.of(list, total, pageNo, pageSize);
    }

    @Override
    public PageResult<ConversationVO> staffPrivatePage(int page, int size) {
        int pageNo = Math.max(page, 1);
        int pageSize = size <= 0 ? 20 : Math.min(size, 100);
        List<ConversationVO> list = conversationMapper.selectPrivatePage(SecurityUtils.currentUserId(),
                (pageNo - 1) * pageSize, pageSize);
        int total = conversationMapper.countPrivate();
        return PageResult.of(list, total, pageNo, pageSize);
    }

    @Override
    public List<UserBriefVO> searchUsers(String keyword) {
        String kw = keyword == null ? "" : keyword.trim();
        return userMapper.searchBrief(kw, SecurityUtils.currentUserId(), 10);
    }

    private Conversation requireConversation(Long conversationId) {
        Conversation conv = conversationMapper.selectById(conversationId);
        if (conv == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "会话不存在");
        }
        return conv;
    }

    private boolean isParticipant(Conversation conv, Long uid) {
        if (TYPE_PRIVATE.equals(conv.getType())) {
            return uid.equals(conv.getUserAId()) || uid.equals(conv.getUserBId());
        }
        return uid.equals(conv.getUserAId());
    }

    private boolean hasPerm(LoginUser user, String perm) {
        return user.getPermissions() != null && user.getPermissions().contains(perm);
    }
}