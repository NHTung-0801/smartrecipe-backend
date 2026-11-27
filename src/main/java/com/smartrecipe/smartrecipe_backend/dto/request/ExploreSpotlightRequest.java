package com.smartrecipe.smartrecipe_backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExploreSpotlightRequest {

    @NotBlank(message = "Chế độ hiển thị Tâm điểm không được để trống")
    private String mode; // AUTO | MANUAL

    private String badgeLabel;

    private List<Long> pinnedRecipeIds;
}
