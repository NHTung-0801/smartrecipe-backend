package com.smartrecipe.smartrecipe_backend.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartrecipe.smartrecipe_backend.config.AppConfig;
import com.smartrecipe.smartrecipe_backend.dto.request.CommentRequest;
import com.smartrecipe.smartrecipe_backend.dto.response.CommentResponse;
import com.smartrecipe.smartrecipe_backend.entity.Recipe;
import com.smartrecipe.smartrecipe_backend.entity.RecipeComment;
import com.smartrecipe.smartrecipe_backend.entity.User;
import com.smartrecipe.smartrecipe_backend.exception.UnauthorizedException;
import com.smartrecipe.smartrecipe_backend.repository.RecipeCommentRepository;
import com.smartrecipe.smartrecipe_backend.repository.RecipeRepository;
import com.smartrecipe.smartrecipe_backend.repository.UserRepository;
import com.smartrecipe.smartrecipe_backend.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommentServiceImplTest {

    @Mock RecipeCommentRepository commentRepository;
    @Mock RecipeRepository recipeRepository;
    @Mock UserRepository userRepository;
    @Mock NotificationService notificationService;

    private CommentServiceImpl service;
    private User commentOwner;
    private User recipeAuthor;
    private User stranger;

    @BeforeEach
    void setUp() {
        service = new CommentServiceImpl(commentRepository, recipeRepository, userRepository, notificationService);
        commentOwner = User.builder().id(1L).username("commenter").build();
        recipeAuthor = User.builder().id(2L).username("author").build();
        stranger = User.builder().id(3L).username("stranger").build();
    }

    @Test
    void updateCommentRejectsNonOwnerWithUnauthorizedException() {
        Recipe recipe = Recipe.builder().id(10L).author(recipeAuthor).build();
        RecipeComment comment = RecipeComment.builder().id(100L).user(commentOwner).recipe(recipe).content("Old").build();
        when(commentRepository.findById(100L)).thenReturn(Optional.of(comment));

        CommentRequest req = new CommentRequest();
        req.setContent("Hacked");

        assertThatThrownBy(() -> service.updateComment(100L, req, stranger.getId()))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("không có quyền sửa");

        verify(commentRepository, never()).save(any());
    }

    @Test
    void deleteCommentRejectsNonOwnerAndNonAuthorWithUnauthorizedException() {
        Recipe recipe = Recipe.builder().id(10L).author(recipeAuthor).build();
        RecipeComment comment = RecipeComment.builder().id(100L).user(commentOwner).recipe(recipe).content("Old").build();
        when(commentRepository.findById(100L)).thenReturn(Optional.of(comment));

        assertThatThrownBy(() -> service.deleteComment(100L, stranger.getId()))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("không có quyền xóa");

        verify(commentRepository, never()).delete(any());
    }

    @Test
    void getCommentsSerializesTimestampsAsUtcIsoWithZ() throws Exception {
        Instant createdAt = Instant.parse("2026-11-28T14:20:00Z");
        Recipe recipe = Recipe.builder().id(10L).author(recipeAuthor).build();
        RecipeComment comment = RecipeComment.builder()
                .id(100L)
                .user(commentOwner)
                .recipe(recipe)
                .content("Món này ngon quá")
                .createdAt(createdAt)
                .updatedAt(createdAt)
                .build();
        when(recipeRepository.existsById(10L)).thenReturn(true);
        when(commentRepository.findByRecipeIdAndParentIsNullOrderByCreatedAtDesc(10L))
                .thenReturn(List.of(comment));

        List<CommentResponse> results = service.getCommentsByRecipeId(10L);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getCreatedAt()).isEqualTo(createdAt);

        ObjectMapper mapper = new AppConfig().objectMapper();
        String json = mapper.writeValueAsString(results.get(0));
        assertThat(json).contains("\"createdAt\":\"2026-11-28T14:20:00Z\"");
    }
}
