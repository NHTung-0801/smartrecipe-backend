package com.smartrecipe.smartrecipe_backend.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExploreCmsResponse {

    private HeroConfigDto heroConfig;
    private LayoutFlagsDto layoutFlags;
    private SpotlightConfigDto spotlightConfig;
    private EditorialStoryDto activeStory;
    private List<EditorialStoryDto> stories;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HeroConfigDto {
        private String badgeText;
        private String title;
        private String subtitle;
        private String aiCardBadge;
        private String aiCardTitle;
        private String aiCardDescription;
        private String guestCardBadge;
        private String guestCardTitle;
        private String guestCardDescription;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LayoutFlagsDto {
        @Builder.Default
        private boolean showSpotlight = true;
        @Builder.Default
        private boolean showTopics = true;
        @Builder.Default
        private boolean showEditorial = true;
        @Builder.Default
        private boolean showLatest = true;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SpotlightConfigDto {
        @Builder.Default
        private String mode = "AUTO";
        private String badgeLabel;
        @Builder.Default
        private List<Long> pinnedRecipeIds = List.of();
        @Builder.Default
        private List<RecipeSummaryResponse> pinnedRecipes = List.of();
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EditorialStoryDto {
        private Long id;
        private String categoryLabel;
        private String title;
        private String excerpt;
        private String quote;
        private String content;
        private String tipTitle;
        private String tipContent;
        private String authorName;
        private String authorRole;
        private Integer readMinutes;
        private String skillLevel;
        private String coverImageUrl;
        private Boolean isActive;
        private LocalDateTime updatedAt;
    }
}
