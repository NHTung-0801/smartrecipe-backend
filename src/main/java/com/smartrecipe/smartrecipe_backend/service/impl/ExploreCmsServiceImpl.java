package com.smartrecipe.smartrecipe_backend.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartrecipe.smartrecipe_backend.dto.request.EditorialStoryRequest;
import com.smartrecipe.smartrecipe_backend.dto.request.ExploreSiteConfigRequest;
import com.smartrecipe.smartrecipe_backend.dto.request.ExploreSpotlightRequest;
import com.smartrecipe.smartrecipe_backend.dto.response.ExploreCmsResponse;
import com.smartrecipe.smartrecipe_backend.dto.response.ExploreCmsResponse.EditorialStoryDto;
import com.smartrecipe.smartrecipe_backend.dto.response.ExploreCmsResponse.HeroConfigDto;
import com.smartrecipe.smartrecipe_backend.dto.response.ExploreCmsResponse.LayoutFlagsDto;
import com.smartrecipe.smartrecipe_backend.dto.response.ExploreCmsResponse.SpotlightConfigDto;
import com.smartrecipe.smartrecipe_backend.dto.response.RecipeSummaryResponse;
import com.smartrecipe.smartrecipe_backend.entity.EditorialStory;
import com.smartrecipe.smartrecipe_backend.entity.Recipe;
import com.smartrecipe.smartrecipe_backend.entity.SiteConfig;
import com.smartrecipe.smartrecipe_backend.enums.RecipeStatus;
import com.smartrecipe.smartrecipe_backend.exception.BadRequestException;
import com.smartrecipe.smartrecipe_backend.exception.ResourceNotFoundException;
import com.smartrecipe.smartrecipe_backend.repository.EditorialStoryRepository;
import com.smartrecipe.smartrecipe_backend.repository.RecipeRepository;
import com.smartrecipe.smartrecipe_backend.repository.SiteConfigRepository;
import com.smartrecipe.smartrecipe_backend.service.ExploreCmsService;
import com.smartrecipe.smartrecipe_backend.service.RecipeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class ExploreCmsServiceImpl implements ExploreCmsService {

    public static final String KEY_HERO = "explore.hero";
    public static final String KEY_LAYOUT = "explore.layout";
    public static final String KEY_SPOTLIGHT = "explore.spotlight";
    private static final int MAX_PINNED_SPOTLIGHT = 5;

    private final SiteConfigRepository siteConfigRepository;
    private final EditorialStoryRepository editorialStoryRepository;
    private final RecipeRepository recipeRepository;
    private final RecipeService recipeService;
    private final ObjectMapper objectMapper;

    @Override
    @Cacheable("explore_cms")
    @Transactional(readOnly = true)
    public ExploreCmsResponse getPublicExploreCms() {
        HeroConfigDto heroConfig = readConfig(KEY_HERO, HeroConfigDto.class, defaultHeroConfig());
        LayoutFlagsDto layoutFlags = readConfig(KEY_LAYOUT, LayoutFlagsDto.class, defaultLayoutFlags());
        SpotlightConfigDto spotlightConfig = resolveSpotlightConfig();
        EditorialStoryDto activeStory = editorialStoryRepository.findFirstByIsActiveTrueOrderByUpdatedAtDesc()
                .map(this::mapStory)
                .orElse(null);

        return ExploreCmsResponse.builder()
                .heroConfig(heroConfig)
                .layoutFlags(layoutFlags)
                .spotlightConfig(spotlightConfig)
                .activeStory(activeStory)
                .build();
    }

    @Override
    public ExploreCmsResponse getAdminExploreCms() {
        HeroConfigDto heroConfig = readConfig(KEY_HERO, HeroConfigDto.class, defaultHeroConfig());
        LayoutFlagsDto layoutFlags = readConfig(KEY_LAYOUT, LayoutFlagsDto.class, defaultLayoutFlags());
        SpotlightConfigDto spotlightConfig = resolveSpotlightConfig();
        List<EditorialStory> entities = editorialStoryRepository.findAllByOrderByIsActiveDescUpdatedAtDesc();
        if (entities.isEmpty() && editorialStoryRepository.count() == 0) {
            EditorialStory seeded = editorialStoryRepository.save(defaultEditorialStory());
            if (seeded != null) {
                entities = List.of(seeded);
            }
        }
        List<EditorialStoryDto> stories = entities.stream()
                .map(this::mapStory)
                .collect(Collectors.toList());
        EditorialStoryDto activeStory = stories.stream()
                .filter(s -> Boolean.TRUE.equals(s.getIsActive()))
                .findFirst()
                .orElse(null);

        return ExploreCmsResponse.builder()
                .heroConfig(heroConfig)
                .layoutFlags(layoutFlags)
                .spotlightConfig(spotlightConfig)
                .activeStory(activeStory)
                .stories(stories)
                .build();
    }

    @Override
    @CacheEvict(value = "explore_cms", allEntries = true)
    public ExploreCmsResponse updateSiteConfig(ExploreSiteConfigRequest request) {
        if (request == null) {
            throw new BadRequestException("Dữ liệu cấu hình không hợp lệ");
        }
        if (request.getHeroConfig() != null) {
            saveConfig(KEY_HERO, mergeHeroDefaults(request.getHeroConfig()));
        }
        if (request.getLayoutFlags() != null) {
            saveConfig(KEY_LAYOUT, request.getLayoutFlags());
        }
        return getAdminExploreCms();
    }

    @Override
    @CacheEvict(value = "explore_cms", allEntries = true)
    public ExploreCmsResponse updateSpotlightConfig(ExploreSpotlightRequest request) {
        if (request == null || request.getMode() == null) {
            throw new BadRequestException("Chế độ Tâm điểm không hợp lệ");
        }
        String normalizedMode = request.getMode().trim().toUpperCase();
        if (!"AUTO".equals(normalizedMode) && !"MANUAL".equals(normalizedMode)) {
            throw new BadRequestException("Chế độ Tâm điểm chỉ hỗ trợ AUTO hoặc MANUAL");
        }

        List<Long> cleanIds = normalizePinnedIds(request.getPinnedRecipeIds());
        if (cleanIds.size() > MAX_PINNED_SPOTLIGHT) {
            throw new BadRequestException("Chỉ có thể ghim tối đa " + MAX_PINNED_SPOTLIGHT + " công thức Tâm điểm");
        }
        if ("MANUAL".equals(normalizedMode) && cleanIds.isEmpty()) {
            throw new BadRequestException("Vui lòng chọn ít nhất 1 công thức PUBLIC khi bật chế độ ghim thủ công");
        }

        if (!cleanIds.isEmpty()) {
            Map<Long, Recipe> foundMap = recipeRepository.findAllById(cleanIds).stream()
                    .collect(Collectors.toMap(Recipe::getId, r -> r));
            for (Long recipeId : cleanIds) {
                Recipe recipe = foundMap.get(recipeId);
                if (recipe == null || recipe.getStatus() != RecipeStatus.PUBLIC) {
                    throw new BadRequestException("Công thức ID=" + recipeId + " không tồn tại hoặc chưa ở trạng thái PUBLIC");
                }
            }
        }

        SpotlightConfigDto toSave = SpotlightConfigDto.builder()
                .mode(normalizedMode)
                .badgeLabel(hasText(request.getBadgeLabel()) ? request.getBadgeLabel().trim() : null)
                .pinnedRecipeIds(cleanIds)
                .build();
        saveConfig(KEY_SPOTLIGHT, toSave);
        return getAdminExploreCms();
    }

    @Override
    @CacheEvict(value = "explore_cms", allEntries = true)
    public EditorialStoryDto createStory(EditorialStoryRequest request) {
        boolean activateNow = Boolean.TRUE.equals(request.getIsActive());
        if (activateNow) {
            editorialStoryRepository.deactivateAll();
        }
        EditorialStory story = EditorialStory.builder()
                .categoryLabel(defaultIfBlank(request.getCategoryLabel(), "Góc Bếp Trưởng • Kỹ thuật nấu nướng"))
                .title(request.getTitle().trim())
                .excerpt(trimOrNull(request.getExcerpt()))
                .quote(trimOrNull(request.getQuote()))
                .content(request.getContent().trim())
                .tipTitle(defaultIfBlank(request.getTipTitle(), "Mẹo bếp trưởng"))
                .tipContent(trimOrNull(request.getTipContent()))
                .authorName(defaultIfBlank(request.getAuthorName(), "Đội ngũ Smart Recipe"))
                .authorRole(defaultIfBlank(request.getAuthorRole(), "Cố vấn ẩm thực Smart Recipe"))
                .readMinutes(request.getReadMinutes() != null ? request.getReadMinutes() : 3)
                .skillLevel(defaultIfBlank(request.getSkillLevel(), "Cơ bản"))
                .coverImageUrl(trimOrNull(request.getCoverImageUrl()))
                .isActive(activateNow)
                .build();

        return mapStory(editorialStoryRepository.save(story));
    }

    @Override
    @CacheEvict(value = "explore_cms", allEntries = true)
    public EditorialStoryDto updateStory(Long id, EditorialStoryRequest request) {
        EditorialStory story = editorialStoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài viết với ID: " + id));

        if (Boolean.TRUE.equals(request.getIsActive()) && !Boolean.TRUE.equals(story.getIsActive())) {
            editorialStoryRepository.deactivateAll();
            story.setIsActive(true);
        } else if (Boolean.FALSE.equals(request.getIsActive())) {
            story.setIsActive(false);
        }

        story.setCategoryLabel(defaultIfBlank(request.getCategoryLabel(), "Góc Bếp Trưởng • Kỹ thuật nấu nướng"));
        story.setTitle(request.getTitle().trim());
        story.setExcerpt(trimOrNull(request.getExcerpt()));
        story.setQuote(trimOrNull(request.getQuote()));
        story.setContent(request.getContent().trim());
        story.setTipTitle(defaultIfBlank(request.getTipTitle(), "Mẹo bếp trưởng"));
        story.setTipContent(trimOrNull(request.getTipContent()));
        story.setAuthorName(defaultIfBlank(request.getAuthorName(), "Đội ngũ Smart Recipe"));
        story.setAuthorRole(defaultIfBlank(request.getAuthorRole(), "Cố vấn ẩm thực Smart Recipe"));
        story.setReadMinutes(request.getReadMinutes() != null ? request.getReadMinutes() : 3);
        story.setSkillLevel(defaultIfBlank(request.getSkillLevel(), "Cơ bản"));
        story.setCoverImageUrl(trimOrNull(request.getCoverImageUrl()));

        return mapStory(editorialStoryRepository.save(story));
    }

    @Override
    @CacheEvict(value = "explore_cms", allEntries = true)
    public EditorialStoryDto activateStory(Long id) {
        EditorialStory story = editorialStoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài viết với ID: " + id));
        editorialStoryRepository.deactivateAll();
        story.setIsActive(true);
        return mapStory(editorialStoryRepository.save(story));
    }

    @Override
    @CacheEvict(value = "explore_cms", allEntries = true)
    public void deleteStory(Long id) {
        if (!editorialStoryRepository.existsById(id)) {
            throw new ResourceNotFoundException("Không tìm thấy bài viết với ID: " + id);
        }
        editorialStoryRepository.deleteById(id);
    }

    private SpotlightConfigDto resolveSpotlightConfig() {
        SpotlightConfigDto stored = readConfig(KEY_SPOTLIGHT, SpotlightConfigDto.class, SpotlightConfigDto.builder()
                .mode("AUTO")
                .pinnedRecipeIds(List.of())
                .build());
        List<Long> pinnedIds = stored.getPinnedRecipeIds() != null ? stored.getPinnedRecipeIds() : List.of();
        List<RecipeSummaryResponse> pinnedRecipes = List.of();
        if ("MANUAL".equalsIgnoreCase(stored.getMode()) && !pinnedIds.isEmpty()) {
            pinnedRecipes = recipeService.getPublicRecipesByIds(pinnedIds);
        }
        List<Long> validIds = pinnedRecipes.isEmpty() && "MANUAL".equalsIgnoreCase(stored.getMode())
                ? List.of()
                : pinnedIds;

        return SpotlightConfigDto.builder()
                .mode(hasText(stored.getMode()) ? stored.getMode().toUpperCase() : "AUTO")
                .badgeLabel(stored.getBadgeLabel())
                .pinnedRecipeIds(validIds)
                .pinnedRecipes(pinnedRecipes)
                .build();
    }

    private <T> T readConfig(String key, Class<T> clazz, T fallback) {
        return siteConfigRepository.findById(key)
                .map(SiteConfig::getConfigJson)
                .filter(ExploreCmsServiceImpl::hasText)
                .map(json -> {
                    try {
                        return objectMapper.readValue(json, clazz);
                    } catch (JsonProcessingException e) {
                        log.warn("Không đọc được cấu hình CMS key={}: {}", key, e.getMessage());
                        return fallback;
                    }
                })
                .orElse(fallback);
    }

    private void saveConfig(String key, Object value) {
        try {
            String json = objectMapper.writeValueAsString(value);
            SiteConfig entity = siteConfigRepository.findById(key)
                    .orElse(SiteConfig.builder().configKey(key).build());
            entity.setConfigJson(json);
            siteConfigRepository.save(entity);
        } catch (JsonProcessingException e) {
            throw new BadRequestException("Không thể lưu cấu hình CMS: " + e.getMessage());
        }
    }

    private List<Long> normalizePinnedIds(List<Long> ids) {
        if (ids == null) return List.of();
        Set<Long> unique = new LinkedHashSet<>();
        for (Long id : ids) {
            if (id != null && id > 0) {
                unique.add(id);
            }
        }
        return List.copyOf(unique);
    }

    private HeroConfigDto defaultHeroConfig() {
        return HeroConfigDto.builder()
                .badgeText("Khám phá ẩm thực mỗi ngày")
                .title("Thắp sáng niềm đam mê vào bếp")
                .subtitle("Tìm kiếm cảm hứng, biến tấu nguyên liệu thông minh và sẻ chia công thức độc đáo cùng hàng ngàn đầu bếp gia đình.")
                .aiCardBadge("Trợ lý AI Bếp Thông Minh")
                .aiCardTitle("Tủ lạnh đang có gì?")
                .aiCardDescription("Nhập nguyên liệu bạn đang có sẵn, AI Chef sẽ tự động gợi ý món ngon phù hợp trong vài giây.")
                .guestCardBadge("Sổ tay vào bếp")
                .guestCardTitle("Ghi lại nhật ký nấu nướng")
                .guestCardDescription("Lưu giữ kỷ niệm mỗi lần vào bếp, đo lường khẩu phần và tích lũy huy hiệu vinh danh ẩm thực.")
                .build();
    }

    private HeroConfigDto mergeHeroDefaults(HeroConfigDto input) {
        HeroConfigDto d = defaultHeroConfig();
        return HeroConfigDto.builder()
                .badgeText(defaultIfBlank(input.getBadgeText(), d.getBadgeText()))
                .title(defaultIfBlank(input.getTitle(), d.getTitle()))
                .subtitle(defaultIfBlank(input.getSubtitle(), d.getSubtitle()))
                .aiCardBadge(defaultIfBlank(input.getAiCardBadge(), d.getAiCardBadge()))
                .aiCardTitle(defaultIfBlank(input.getAiCardTitle(), d.getAiCardTitle()))
                .aiCardDescription(defaultIfBlank(input.getAiCardDescription(), d.getAiCardDescription()))
                .guestCardBadge(defaultIfBlank(input.getGuestCardBadge(), d.getGuestCardBadge()))
                .guestCardTitle(defaultIfBlank(input.getGuestCardTitle(), d.getGuestCardTitle()))
                .guestCardDescription(defaultIfBlank(input.getGuestCardDescription(), d.getGuestCardDescription()))
                .build();
    }

    private EditorialStory defaultEditorialStory() {
        return EditorialStory.builder()
                .categoryLabel("Góc Bếp Trưởng • Kỹ thuật nấu nướng")
                .title("Bí quyết từ Bếp trưởng: Nghệ thuật kiểm soát nhiệt khi áp chảo bít tết")
                .excerpt("Bít tết mềm mọng không chỉ đến từ thăn bò đắt tiền, mà cốt lõi nằm ở nhiệt độ chảo gang, thời điểm hạ bơ tỏi thảo mộc và khoảng \"thời gian nghỉ\" vàng (resting time) giúp giữ trọn vẹn từng giọt nước ngọt tự nhiên.")
                .quote("\"Một miếng bít tết hoàn hảo phải sở hữu lớp vỏ ngoài nâu cánh gián giòn thơm (phản ứng Maillard) nhưng bên trong vẫn giữ nguyên màu hồng ngọc mọng nước. Dưới đây là 4 quy tắc vàng bất biến.\"")
                .content("""
                        1. Đưa thịt về nhiệt độ phòng trước khi áp chảo (Room Temperature)
                        Sai lầm phổ biến nhất là lấy thịt từ ngăn mát tủ lạnh và cho ngay lên chảo. Miếng thịt lạnh buốt sẽ lập tức kéo tụt nhiệt độ chảo gang, làm nước thịt tiết ra và thịt bị luộc chín thay vì áp chảo xém vàng. Hãy lấy thịt ra trước 20 - 30 phút, dùng khăn giấy thấm thật khô bề mặt thịt.

                        2. Chảo gang bốc khói nhẹ (Smoking Hot Pan)
                        Sử dụng chảo gang hoặc chảo đáy dày giữ nhiệt tốt. Làm nóng chảo đến khi bắt đầu thấy làn khói mỏng bốc lên. Cho một muỗng dầu ăn có điểm khói cao (như dầu hướng dương hoặc bơ Ghee). Áp chảo mỗi mặt khoảng 2 đến 2.5 phút tuỳ độ dày.

                        3. Kỹ thuật Arrosé (Rưới bơ tỏi & thảo mộc nóng)
                        Khi lật mặt thịt thứ hai được 1 phút, hãy hạ nhỏ lửa. Thả vào chảo 2-3 thìa bơ lạt nguyên chất, vài tép tỏi đập dập và nhánh hương thảo (rosemary), rồi liên tục múc bơ rưới đều lên mặt thịt.

                        4. Thời gian nghỉ (Resting Time) - Bí mật giữ trọn nước ngọt
                        Tuyệt đối không cắt thịt ngay khi vừa nhấc ra khỏi chảo! Hãy gắp thịt ra đĩa hoặc thớt gỗ ấm và để nghỉ 5 - 7 phút để các sợi cơ thư giãn và phân bổ nước ngọt đều khắp miếng thịt.""")
                .tipTitle("Mẹo nêm gia vị chuẩn")
                .tipContent("Chỉ nên rắc muối biển hạt to (kosher salt) và tiêu đen xay vỡ ngay trước khi cho vào chảo tối đa 2 phút. Rắc muối quá sớm sẽ hút ẩm ra bề mặt khiến thịt bị ướt và khó tạo lớp vỏ giòn.")
                .authorName("Chef Tuấn Anh")
                .authorRole("Cố vấn ẩm thực Smart Recipe")
                .readMinutes(3)
                .skillLevel("Trung cấp")
                .coverImageUrl("https://images.unsplash.com/photo-1544025162-d76694265947?w=1200&auto=format&fit=crop&q=80")
                .isActive(true)
                .build();
    }

    private LayoutFlagsDto defaultLayoutFlags() {
        return LayoutFlagsDto.builder()
                .showSpotlight(true)
                .showTopics(true)
                .showEditorial(true)
                .showLatest(true)
                .build();
    }

    private EditorialStoryDto mapStory(EditorialStory story) {
        return EditorialStoryDto.builder()
                .id(story.getId())
                .categoryLabel(story.getCategoryLabel())
                .title(story.getTitle())
                .excerpt(story.getExcerpt())
                .quote(story.getQuote())
                .content(story.getContent())
                .tipTitle(story.getTipTitle())
                .tipContent(story.getTipContent())
                .authorName(story.getAuthorName())
                .authorRole(story.getAuthorRole())
                .readMinutes(story.getReadMinutes())
                .skillLevel(story.getSkillLevel())
                .coverImageUrl(story.getCoverImageUrl())
                .isActive(story.getIsActive())
                .updatedAt(story.getUpdatedAt())
                .build();
    }

    private static boolean hasText(String s) {
        return s != null && !s.trim().isEmpty();
    }

    private static String trimOrNull(String s) {
        return hasText(s) ? s.trim() : null;
    }

    private static String defaultIfBlank(String s, String fallback) {
        return hasText(s) ? s.trim() : fallback;
    }
}
