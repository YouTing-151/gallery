package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.dto.CollectionRequest;
import com.gallery.gallerybackend.dto.CollectionVO;
import com.gallery.gallerybackend.entity.Album;
import com.gallery.gallerybackend.mapper.AlbumMapper;
import com.gallery.gallerybackend.service.impl.AlbumServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 合集业务单元测试
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AlbumServiceImplTest {

    @Mock
    private AlbumMapper albumMapper;

    @InjectMocks
    private AlbumServiceImpl albumService;

    private Album buildAlbum(Long id, Long parentId, String name) {
        Album album = new Album();
        album.setId(id);
        album.setParentId(parentId);
        album.setName(name);
        album.setSort(0);
        return album;
    }

    private CollectionRequest buildRequest(String name, Long parentId) {
        CollectionRequest request = new CollectionRequest();
        request.setName(name);
        request.setParentId(parentId);
        request.setSort(0);
        return request;
    }

    @Test
    @DisplayName("新增子合集：父合集不存在时拒绝并提示")
    void createRejectsMissingParent() {
        when(albumMapper.selectById(999L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> albumService.create(buildRequest("风景照", 999L)));

        assertTrue(ex.getMessage().contains("父合集不存在"));
        verify(albumMapper, never()).insert(any(Album.class));
    }

    @Test
    @DisplayName("新增子合集：父合集存在时正常插入并回传主键")
    void createAcceptsExistingParent() {
        when(albumMapper.selectById(1L)).thenReturn(buildAlbum(1L, 0L, "摄影"));
        when(albumMapper.insert(any(Album.class))).thenAnswer(invocation -> {
            Album album = invocation.getArgument(0);
            album.setId(88L);
            return 1;
        });

        Long id = albumService.create(buildRequest("风景照", 1L));

        assertEquals(88L, id);
        ArgumentCaptor<Album> captor = ArgumentCaptor.forClass(Album.class);
        verify(albumMapper).insert(captor.capture());
        assertEquals(1L, captor.getValue().getParentId());
    }

    @Test
    @DisplayName("修改合集：把自身设为父合集被拒绝")
    void updateRejectsSelfAsParent() {
        when(albumMapper.selectById(5L)).thenReturn(buildAlbum(5L, 0L, "摄影"));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> albumService.update(5L, buildRequest("摄影", 5L)));

        assertTrue(ex.getMessage().contains("父合集不能是自己"));
        verify(albumMapper, never()).update(any(Album.class));
    }

    @Test
    @DisplayName("修改合集：把子孙设成自己的父合集被拒绝（防环）")
    void updateRejectsDescendantAsParent() {
        // 5 是 20 的父，20 是 30 的父；要把 5 的父改成 30 就成环
        when(albumMapper.selectById(5L)).thenReturn(buildAlbum(5L, 0L, "摄影"));
        when(albumMapper.selectById(30L)).thenReturn(buildAlbum(30L, 20L, "三级"));
        when(albumMapper.selectById(20L)).thenReturn(buildAlbum(20L, 5L, "二级"));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> albumService.update(5L, buildRequest("摄影", 30L)));

        assertTrue(ex.getMessage().contains("子合集"));
        verify(albumMapper, never()).update(any(Album.class));
    }

    @Test
    @DisplayName("删除合集：还有子合集时拒绝")
    void deleteRejectsWhenHasChildren() {
        when(albumMapper.selectById(2L)).thenReturn(buildAlbum(2L, 0L, "摄影"));
        when(albumMapper.countChildren(2L)).thenReturn(3);

        BusinessException ex = assertThrows(BusinessException.class, () -> albumService.delete(2L));

        assertTrue(ex.getMessage().contains("子合集"));
        verify(albumMapper, never()).deleteById(anyLong());
    }

    @Test
    @DisplayName("删除合集：没有子合集和作品时才真正删除")
    void deletePassesWhenEmpty() {
        when(albumMapper.selectById(7L)).thenReturn(buildAlbum(7L, 0L, "空合集"));
        when(albumMapper.countChildren(7L)).thenReturn(0);
        when(albumMapper.countWorks(7L)).thenReturn(0);

        albumService.delete(7L);

        verify(albumMapper).deleteById(7L);
    }

    @Test
    @DisplayName("树形组装：三层结构正确嵌套")
    void treeBuildsThreeLevels() {
        Album root = buildAlbum(1L, 0L, "一级");
        Album second = buildAlbum(2L, 1L, "二级");
        Album third = buildAlbum(3L, 2L, "三级");
        Album otherRoot = buildAlbum(4L, 0L, "另一个一级");
        when(albumMapper.selectAll()).thenReturn(List.of(root, second, third, otherRoot));

        List<CollectionVO> tree = albumService.tree();

        assertEquals(2, tree.size());
        assertEquals("一级", tree.get(0).getName());
        assertEquals(1, tree.get(0).getChildren().size());
        assertEquals("二级", tree.get(0).getChildren().get(0).getName());
        assertEquals(1, tree.get(0).getChildren().get(0).getChildren().size());
        assertEquals("三级", tree.get(0).getChildren().get(0).getChildren().get(0).getName());
        assertTrue(tree.get(0).getChildren().get(0).getChildren().get(0).getChildren().isEmpty());
    }
}
