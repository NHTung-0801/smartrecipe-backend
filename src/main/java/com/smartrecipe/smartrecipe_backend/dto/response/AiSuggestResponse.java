package com.smartrecipe.smartrecipe_backend.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * Response DTO trả về cho frontend sau khi gọi AI gợi ý công thức.
 * Chứa toàn bộ thông tin công thức + logId để phục vụ lưu công thức.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiSuggestResponse {

    /** ID của AiSuggestionLog — dùng khi user muốn lưu thành công thức thật */
    private Long logId;

    /** Tên món ăn */
    private String title;

    /** Mô tả món ăn */
    private String description;

    /** Số suất ăn cơ bản */
    private Integer baseServings;

    /** Thời gian chuẩn bị (phút) */
    private Integer prepTime;

    /** Thời gian nấu (phút) */
    private Integer cookTime;

    /** Độ khó: EASY, MEDIUM, HARD */
    private String difficulty;

    /** Dinh dưỡng ước tính cho toàn bộ món ăn (theo baseServings khẩu phần) */
    private NutritionItem nutrition;

    /** Danh sách nguyên liệu */
    private List<IngredientItem> ingredients;

    /** Danh sách các bước nấu */
    private List<StepItem> steps;

    /** User có thể lưu thành công thức không (luôn true nếu gọi thành công) */
    private boolean canSave;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class NutritionItem {
        private Integer calories;
        private Integer protein;
        private Integer carbs;
        private Integer fat;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class IngredientItem {
        private String ingredientName;
        private BigDecimal amount;
        private String unit;
        /** Dinh dưỡng ước tính per 100g — AI trả về, dùng khi tạo nguyên liệu mới */
        private BigDecimal caloriesPer100g;
        private BigDecimal protein;
        private BigDecimal fat;
        private BigDecimal carbs;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StepItem {
        private Integer stepNumber;
        private String instruction;
    }
}
