package com.smartrecipe.smartrecipe_backend.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EditorialStoryRequest {

    private String categoryLabel;

    @NotBlank(message = "Tiêu đề bài viết không được để trống")
    private String title;

    private String excerpt;

    private String quote;

    @NotBlank(message = "Nội dung chi tiết không được để trống")
    private String content;

    private String tipTitle;

    private String tipContent;

    private String authorName;

    private String authorRole;

    @Min(value = 1, message = "Thời gian đọc tối thiểu là 1 phút")
    private Integer readMinutes;

    private String skillLevel;

    private String coverImageUrl;

    private Boolean isActive;
}
