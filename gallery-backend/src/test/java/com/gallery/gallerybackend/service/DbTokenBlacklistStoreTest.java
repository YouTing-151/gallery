package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.entity.TokenBlacklist;
import com.gallery.gallerybackend.mapper.TokenBlacklistMapper;
import com.gallery.gallerybackend.service.impl.DbTokenBlacklistStore;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 数据库版令牌黑名单测试
 */
@ExtendWith(MockitoExtension.class)
class DbTokenBlacklistStoreTest {

    @Mock
    private TokenBlacklistMapper tokenBlacklistMapper;

    @InjectMocks
    private DbTokenBlacklistStore store;

    @Test
    @DisplayName("加入黑名单：写入摘要与过期时间，并清理过期记录")
    void addInsertsAndCleanExpired() {
        LocalDateTime expireTime = LocalDateTime.now().plusHours(2);
        store.add("hash-64", 7L, expireTime);

        ArgumentCaptor<TokenBlacklist> captor = ArgumentCaptor.forClass(TokenBlacklist.class);
        verify(tokenBlacklistMapper).insert(captor.capture());
        assertEquals("hash-64", captor.getValue().getTokenHash());
        assertEquals(7L, captor.getValue().getUserId());
        assertEquals(expireTime, captor.getValue().getExpireTime());
        verify(tokenBlacklistMapper).deleteExpired(any());
    }

    @Test
    @DisplayName("黑名单命中返回 true，未命中返回 false")
    void isBlacklisted() {
        when(tokenBlacklistMapper.countValid(anyString(), any())).thenReturn(1);
        assertTrue(store.isBlacklisted("hash-64"));

        when(tokenBlacklistMapper.countValid(anyString(), any())).thenReturn(0);
        assertFalse(store.isBlacklisted("hash-64"));
    }

    @Test
    @DisplayName("模式标识为 db")
    void modeIsDb() {
        assertEquals("db", store.mode());
    }
}
