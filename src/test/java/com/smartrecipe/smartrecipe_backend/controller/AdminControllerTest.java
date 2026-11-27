package com.smartrecipe.smartrecipe_backend.controller;

import com.smartrecipe.smartrecipe_backend.dto.request.TagRequest;
import com.smartrecipe.smartrecipe_backend.service.impl.AisleServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.reflect.Method;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AdminControllerTest {

    @Test
    void ingredientMutationEndpointsEvictIngredientCaches() throws NoSuchMethodException {
        Method createMethod = AdminController.class.getMethod("createIngredient", Map.class);
        Method updateMethod = AdminController.class.getMethod("updateIngredient", Long.class, Map.class);
        Method deleteMethod = AdminController.class.getMethod("deleteIngredient", Long.class);

        for (Method method : new Method[]{createMethod, updateMethod, deleteMethod}) {
            CacheEvict cacheEvict = method.getAnnotation(CacheEvict.class);
            assertThat(cacheEvict)
                    .as("Expected @CacheEvict on AdminController.%s", method.getName())
                    .isNotNull();
            assertThat(cacheEvict.value())
                    .containsExactlyInAnyOrder("ingredients_search", "ingredients_by_aisle", "ingredient");
            assertThat(cacheEvict.allEntries()).isTrue();
        }
    }

    @Test
    void tagUpdateAndDeleteEndpointsRequireAdminRole() throws NoSuchMethodException {
        Method updateTag = TagController.class.getMethod("updateTag", Integer.class, TagRequest.class);
        Method deleteTag = TagController.class.getMethod("deleteTag", Integer.class);

        for (Method method : new Method[]{updateTag, deleteTag}) {
            PreAuthorize preAuthorize = method.getAnnotation(PreAuthorize.class);
            assertThat(preAuthorize)
                    .as("Expected @PreAuthorize on TagController.%s", method.getName())
                    .isNotNull();
            assertThat(preAuthorize.value()).isEqualTo("hasRole('ADMIN')");
        }
    }

    @Test
    void aisleUpdateAndDeleteEvictIngredientCachesAsWell() throws NoSuchMethodException {
        Method updateAisle = AisleServiceImpl.class.getMethod("updateAisle", Integer.class, String.class);
        Method deleteAisle = AisleServiceImpl.class.getMethod("deleteAisle", Integer.class);

        for (Method method : new Method[]{updateAisle, deleteAisle}) {
            CacheEvict cacheEvict = method.getAnnotation(CacheEvict.class);
            assertThat(cacheEvict)
                    .as("Expected @CacheEvict on AisleServiceImpl.%s", method.getName())
                    .isNotNull();
            assertThat(cacheEvict.value())
                    .contains("aisles", "aisle", "ingredients_by_aisle", "ingredient", "ingredients_search");
            assertThat(cacheEvict.allEntries()).isTrue();
        }
    }
}

