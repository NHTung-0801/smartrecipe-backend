package com.smartrecipe.smartrecipe_backend.controller;

import com.smartrecipe.smartrecipe_backend.dto.request.AiSuggestRequest;
import com.smartrecipe.smartrecipe_backend.dto.response.AiSuggestResponse;
import com.smartrecipe.smartrecipe_backend.entity.User;
import com.smartrecipe.smartrecipe_backend.repository.UserRepository;
import com.smartrecipe.smartrecipe_backend.service.AiGenerationLock;
import com.smartrecipe.smartrecipe_backend.service.AiService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;

import java.security.Principal;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AiControllerLockTest {
    @Mock AiService aiService;
    @Mock UserRepository userRepository;
    @Mock AiGenerationLock generationLock;

    private AiController controller;
    private final Principal principal = () -> "owner";

    @BeforeEach
    void setUp() {
        controller = new AiController(aiService, userRepository, generationLock);
        when(userRepository.findByUsername("owner"))
                .thenReturn(Optional.of(User.builder().id(7L).username("owner").build()));
        when(generationLock.withLock(eq(7L), any())).thenAnswer(invocation -> {
            Supplier<?> work = invocation.getArgument(1);
            return work.get();
        });
    }

    @Test
    void pantrySuggestionRunsUnderUserLock() {
        AiSuggestResponse response = AiSuggestResponse.builder().title("Món từ tủ").build();
        when(aiService.suggestFromPantry(7L)).thenReturn(response);

        assertThat(controller.suggestFromPantry(principal).getBody().getData()).isSameAs(response);
        verify(generationLock).withLock(eq(7L), any());
    }

    @Test
    void customSuggestionUsesTheSameUserLock() {
        AiSuggestResponse response = AiSuggestResponse.builder().title("Món tự nhập").build();
        when(aiService.suggestFromInput(7L, List.of("thịt bò"))).thenReturn(response);

        AiSuggestRequest request = AiSuggestRequest.builder().ingredients(List.of("thịt bò")).build();
        assertThat(controller.suggestFromInput(principal, request).getBody().getData()).isSameAs(response);
        verify(generationLock).withLock(eq(7L), any());
    }
}
