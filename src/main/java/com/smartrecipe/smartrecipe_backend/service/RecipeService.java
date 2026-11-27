package com.smartrecipe.smartrecipe_backend.service;

import com.smartrecipe.smartrecipe_backend.dto.request.RecipeRequest;
import com.smartrecipe.smartrecipe_backend.dto.request.RecipeSearchRequest;
import com.smartrecipe.smartrecipe_backend.dto.response.ImageUploadResponse;
import com.smartrecipe.smartrecipe_backend.dto.response.JournalResponse;
import com.smartrecipe.smartrecipe_backend.dto.response.RecipeResponse;
import com.smartrecipe.smartrecipe_backend.dto.response.RecipeSummaryResponse;
import org.springframework.data.domain.Page;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface RecipeService {

    // CRUD
    RecipeResponse createRecipe(RecipeRequest request, Long userId);

    RecipeResponse getRecipeById(Long id);

    RecipeResponse getRecipeById(Long id, Long viewerId, boolean viewerIsAdmin);

    RecipeResponse updateRecipe(Long id, RecipeRequest request, Long userId);

    void deleteRecipe(Long id, Long userId);

    RecipeResponse changeStatus(Long id, com.smartrecipe.smartrecipe_backend.enums.RecipeStatus status, Long userId);

    /**
     * Ghi nhận buổi nấu ăn và tự động trừ kho theo FEFO.
     *
     * @param id       ID công thức
     * @param userId   ID người dùng
     * @param servings Số khẩu phần thực tế nấu (null = dùng baseServings của công thức)
     * @return JournalResponse chứa deductionSummary (danh sách nguyên liệu đã trừ)
     */
    JournalResponse recordCookSession(Long id, Long userId, Integer servings);

    // My Recipes (Draft & Public, exclude DELETED)
    Page<RecipeSummaryResponse> getMyRecipes(Long userId, int page, int size);
    Page<RecipeSummaryResponse> getMyRecipes(Long userId, String status, int page, int size);

    // Public Recipes (Explore)
    Page<RecipeSummaryResponse> getPublicRecipes(int page, int size, String sortBy);
    Page<RecipeSummaryResponse> getPublicRecipes(int page, int size);
    List<RecipeSummaryResponse> getPublicRecipesByIds(List<Long> ids);

    // Search
    Page<RecipeSummaryResponse> searchRecipes(RecipeSearchRequest request, int page, int size);

    // User Profile
    Page<RecipeSummaryResponse> getUserPublicRecipes(Long userId, int page, int size);

    // Clone
    RecipeResponse cloneRecipe(Long id, Long userId);

    // Like/Unlike
    void likeRecipe(Long recipeId, Long userId);

    void unlikeRecipe(Long recipeId, Long userId);

    List<Long> getLikedRecipeIds(Long userId);

    // Upload image
    ImageUploadResponse uploadRecipeImage(Long recipeId, MultipartFile file, Long userId);

    // Upload step image
    ImageUploadResponse uploadStepImage(Long recipeId, Integer stepNumber, MultipartFile file, Long userId);
}
