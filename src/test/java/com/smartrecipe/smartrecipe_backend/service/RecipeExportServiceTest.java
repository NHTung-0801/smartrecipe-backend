package com.smartrecipe.smartrecipe_backend.service;

import com.smartrecipe.smartrecipe_backend.entity.Recipe;
import com.smartrecipe.smartrecipe_backend.entity.User;
import com.smartrecipe.smartrecipe_backend.enums.RecipeStatus;
import com.smartrecipe.smartrecipe_backend.exception.ResourceNotFoundException;
import com.smartrecipe.smartrecipe_backend.repository.RecipeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecipeExportServiceTest {

    @Mock
    private RecipeRepository recipeRepository;

    private RecipeExportService service;
    private User owner;
    private User otherUser;

    @BeforeEach
    void setUp() {
        service = new RecipeExportService(recipeRepository);
        owner = User.builder().id(1L).username("owner").displayName("Chủ bếp").build();
        otherUser = User.builder().id(2L).username("other").displayName("Người lạ").build();
    }

    @Test
    void privateRecipeIsHiddenFromAnonymousViewerAndOtherUser() {
        Recipe recipe = recipe(10L, owner, RecipeStatus.PRIVATE);
        when(recipeRepository.findById(10L)).thenReturn(Optional.of(recipe));

        assertThatThrownBy(() -> service.exportRecipeToWord(10L))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.exportRecipeToWord(10L, null, false))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.exportRecipeToWord(10L, otherUser.getId(), false))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void draftAndPendingRecipesAreHiddenFromOtherUsers() {
        Recipe draft = recipe(11L, owner, RecipeStatus.DRAFT);
        Recipe pending = recipe(12L, owner, RecipeStatus.PENDING_REVIEW);
        when(recipeRepository.findById(11L)).thenReturn(Optional.of(draft));
        when(recipeRepository.findById(12L)).thenReturn(Optional.of(pending));

        assertThatThrownBy(() -> service.exportRecipeToWord(11L, otherUser.getId(), false))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.exportRecipeToWord(12L, otherUser.getId(), false))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void privateRecipeCanBeExportedByOwnerAndPendingCanBeExportedByAdmin() {
        Recipe privateRecipe = recipe(10L, owner, RecipeStatus.PRIVATE);
        Recipe pendingRecipe = recipe(12L, owner, RecipeStatus.PENDING_REVIEW);
        when(recipeRepository.findById(10L)).thenReturn(Optional.of(privateRecipe));
        when(recipeRepository.findById(12L)).thenReturn(Optional.of(pendingRecipe));

        byte[] ownerBytes = service.exportRecipeToWord(10L, owner.getId(), false);
        byte[] adminBytes = service.exportRecipeToWord(12L, 999L, true);

        assertThat(ownerBytes).isNotEmpty();
        assertThat(adminBytes).isNotEmpty();
    }

    @Test
    void deletedRecipeIsHiddenEvenFromOwnerAndAdmin() {
        Recipe deleted = recipe(13L, owner, RecipeStatus.DELETED);
        when(recipeRepository.findById(13L)).thenReturn(Optional.of(deleted));

        assertThatThrownBy(() -> service.exportRecipeToWord(13L, owner.getId(), false))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.exportRecipeToWord(13L, 999L, true))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private Recipe recipe(Long id, User author, RecipeStatus status) {
        return Recipe.builder()
                .id(id)
                .title("Món ngon")
                .baseServings(2)
                .prepTime(10)
                .cookTime(15)
                .status(status)
                .author(author)
                .ingredients(new ArrayList<>())
                .steps(new ArrayList<>())
                .build();
    }
}
