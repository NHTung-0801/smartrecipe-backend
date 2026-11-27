package com.smartrecipe.smartrecipe_backend.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartrecipe.smartrecipe_backend.dto.request.EditorialStoryRequest;
import com.smartrecipe.smartrecipe_backend.dto.request.ExploreSiteConfigRequest;
import com.smartrecipe.smartrecipe_backend.dto.request.ExploreSpotlightRequest;
import com.smartrecipe.smartrecipe_backend.dto.response.ExploreCmsResponse;
import com.smartrecipe.smartrecipe_backend.dto.response.ExploreCmsResponse.EditorialStoryDto;
import com.smartrecipe.smartrecipe_backend.dto.response.ExploreCmsResponse.HeroConfigDto;
import com.smartrecipe.smartrecipe_backend.dto.response.ExploreCmsResponse.LayoutFlagsDto;
import com.smartrecipe.smartrecipe_backend.dto.response.RecipeSummaryResponse;
import com.smartrecipe.smartrecipe_backend.entity.EditorialStory;
import com.smartrecipe.smartrecipe_backend.entity.Recipe;
import com.smartrecipe.smartrecipe_backend.entity.SiteConfig;
import com.smartrecipe.smartrecipe_backend.enums.RecipeStatus;
import com.smartrecipe.smartrecipe_backend.exception.BadRequestException;
import com.smartrecipe.smartrecipe_backend.repository.EditorialStoryRepository;
import com.smartrecipe.smartrecipe_backend.repository.RecipeRepository;
import com.smartrecipe.smartrecipe_backend.repository.SiteConfigRepository;
import com.smartrecipe.smartrecipe_backend.service.RecipeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExploreCmsServiceImplTest {

    @Mock
    private SiteConfigRepository siteConfigRepository;
    @Mock
    private EditorialStoryRepository editorialStoryRepository;
    @Mock
    private RecipeRepository recipeRepository;
    @Mock
    private RecipeService recipeService;

    private ExploreCmsServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ExploreCmsServiceImpl(
                siteConfigRepository,
                editorialStoryRepository,
                recipeRepository,
                recipeService,
                new ObjectMapper()
        );
    }

    @Test
    @DisplayName("Trả về cấu hình mặc định an toàn khi DB chưa có bản ghi CMS")
    void getPublicExploreCmsReturnsSafeDefaultsWhenEmpty() {
        when(siteConfigRepository.findById(any())).thenReturn(Optional.empty());
        when(editorialStoryRepository.findFirstByIsActiveTrueOrderByUpdatedAtDesc()).thenReturn(Optional.empty());

        ExploreCmsResponse res = service.getPublicExploreCms();

        assertNotNull(res.getHeroConfig());
        assertEquals("Thắp sáng niềm đam mê vào bếp", res.getHeroConfig().getTitle());
        assertNotNull(res.getLayoutFlags());
        assertTrue(res.getLayoutFlags().isShowSpotlight());
        assertTrue(res.getLayoutFlags().isShowEditorial());
        assertEquals("AUTO", res.getSpotlightConfig().getMode());
        assertNull(res.getActiveStory());
    }

    @Test
    @DisplayName("Chặn ghim công thức PRIVATE hoặc không tồn tại vào Spotlight MANUAL")
    void updateSpotlightRejectsNonPublicRecipes() {
        Recipe privateRecipe = Recipe.builder().id(10L).title("Bí mật").status(RecipeStatus.PRIVATE).build();
        when(recipeRepository.findAllById(List.of(10L))).thenReturn(List.of(privateRecipe));

        ExploreSpotlightRequest request = ExploreSpotlightRequest.builder()
                .mode("MANUAL")
                .pinnedRecipeIds(List.of(10L))
                .build();

        assertThrows(BadRequestException.class, () -> service.updateSpotlightConfig(request));
        verify(siteConfigRepository, never()).save(any());
    }

    @Test
    @DisplayName("Lưu cấu hình Spotlight MANUAL thành công và lọc trùng/hiển thị theo thứ tự ghim")
    void updateSpotlightSavesAndResolvesPublicRecipes() {
        Recipe r1 = Recipe.builder().id(1L).title("Phở bò").status(RecipeStatus.PUBLIC).build();
        Recipe r2 = Recipe.builder().id(2L).title("Bún chả").status(RecipeStatus.PUBLIC).build();
        when(recipeRepository.findAllById(List.of(2L, 1L))).thenReturn(List.of(r1, r2));
        when(siteConfigRepository.findById(ExploreCmsServiceImpl.KEY_SPOTLIGHT)).thenReturn(Optional.empty());
        when(siteConfigRepository.findById(ExploreCmsServiceImpl.KEY_HERO)).thenReturn(Optional.empty());
        when(siteConfigRepository.findById(ExploreCmsServiceImpl.KEY_LAYOUT)).thenReturn(Optional.empty());
        when(siteConfigRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(recipeService.getPublicRecipesByIds(List.of(2L, 1L))).thenReturn(List.of(
                RecipeSummaryResponse.builder().id(2L).title("Bún chả").build(),
                RecipeSummaryResponse.builder().id(1L).title("Phở bò").build()
        ));

        // After save, resolveSpotlightConfig reads KEY_SPOTLIGHT again
        when(siteConfigRepository.findById(ExploreCmsServiceImpl.KEY_SPOTLIGHT))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(SiteConfig.builder()
                        .configKey(ExploreCmsServiceImpl.KEY_SPOTLIGHT)
                        .configJson("{\"mode\":\"MANUAL\",\"badgeLabel\":\"Admin chọn\",\"pinnedRecipeIds\":[2,1]}")
                        .build()));

        ExploreCmsResponse res = service.updateSpotlightConfig(ExploreSpotlightRequest.builder()
                .mode("MANUAL")
                .badgeLabel("Admin chọn")
                .pinnedRecipeIds(List.of(2L, 1L, 2L))
                .build());

        assertEquals("MANUAL", res.getSpotlightConfig().getMode());
        assertEquals("Admin chọn", res.getSpotlightConfig().getBadgeLabel());
        assertEquals(2, res.getSpotlightConfig().getPinnedRecipes().size());
        assertEquals(2L, res.getSpotlightConfig().getPinnedRecipes().get(0).getId());
    }

    @Test
    @DisplayName("Kích hoạt bài viết Góc Bếp Trưởng sẽ tắt bài đang active trước đó")
    void activateStoryDeactivatesPreviousActiveStories() {
        EditorialStory story = EditorialStory.builder()
                .id(5L)
                .title("Bí quyết nấu phở")
                .content("Nội dung bài viết")
                .isActive(false)
                .build();
        when(editorialStoryRepository.findById(5L)).thenReturn(Optional.of(story));
        when(editorialStoryRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        EditorialStoryDto dto = service.activateStory(5L);

        verify(editorialStoryRepository).deactivateAll();
        assertTrue(Boolean.TRUE.equals(dto.getIsActive()));
    }

    @Test
    @DisplayName("Cập nhật Hero & Layout config không làm mất giá trị mặc định nếu bỏ trống trường")
    void updateSiteConfigMergesDefaults() {
        when(siteConfigRepository.findById(any())).thenReturn(Optional.empty());
        when(siteConfigRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(editorialStoryRepository.findAllByOrderByIsActiveDescUpdatedAtDesc()).thenReturn(List.of());

        ExploreSiteConfigRequest req = ExploreSiteConfigRequest.builder()
                .heroConfig(HeroConfigDto.builder().title("Mâm cơm cuối tuần").build())
                .layoutFlags(LayoutFlagsDto.builder()
                        .showSpotlight(true)
                        .showTopics(true)
                        .showEditorial(false)
                        .showLatest(true)
                        .build())
                .build();

        service.updateSiteConfig(req);
        verify(siteConfigRepository, times(2)).save(any(SiteConfig.class));
    }

    @Test
    @DisplayName("Tạo bài viết đặt isActive=true sẽ tắt bài cũ trước khi lưu")
    void createActiveStoryDeactivatesPrevious() {
        when(editorialStoryRepository.save(any())).thenAnswer(inv -> {
            EditorialStory e = inv.getArgument(0);
            e.setId(9L);
            return e;
        });

        EditorialStoryDto created = service.createStory(EditorialStoryRequest.builder()
                .title("Kỹ thuật ướp thịt")
                .content("Bước 1...")
                .isActive(true)
                .build());

        verify(editorialStoryRepository).deactivateAll();
        assertEquals(9L, created.getId());
        assertTrue(Boolean.TRUE.equals(created.getIsActive()));
    }

    @Test
    @DisplayName("Trang Admin tự khởi tạo bài viết mặc định Chef Tuấn Anh khi bảng còn trống để Admin chỉnh sửa")
    void getAdminExploreCmsSeedsDefaultStoryWhenEmpty() {
        when(siteConfigRepository.findById(any())).thenReturn(Optional.empty());
        when(editorialStoryRepository.findAllByOrderByIsActiveDescUpdatedAtDesc()).thenReturn(List.of());
        when(editorialStoryRepository.count()).thenReturn(0L);
        when(editorialStoryRepository.save(any())).thenAnswer(inv -> {
            EditorialStory e = inv.getArgument(0);
            e.setId(1L);
            return e;
        });

        ExploreCmsResponse res = service.getAdminExploreCms();

        assertNotNull(res.getStories());
        assertEquals(1, res.getStories().size());
        assertEquals("Chef Tuấn Anh", res.getStories().get(0).getAuthorName());
        assertTrue(Boolean.TRUE.equals(res.getStories().get(0).getIsActive()));
    }
}
