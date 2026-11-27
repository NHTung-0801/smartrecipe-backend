package com.smartrecipe.smartrecipe_backend.service.impl;

import com.smartrecipe.smartrecipe_backend.entity.Notification;
import com.smartrecipe.smartrecipe_backend.entity.User;
import com.smartrecipe.smartrecipe_backend.enums.NotificationType;
import com.smartrecipe.smartrecipe_backend.exception.UnauthorizedException;
import com.smartrecipe.smartrecipe_backend.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

    @Mock NotificationRepository notificationRepository;

    private NotificationServiceImpl service;
    private User recipient;
    private User actor;
    private User stranger;

    @BeforeEach
    void setUp() {
        service = new NotificationServiceImpl(notificationRepository);
        recipient = User.builder().id(1L).username("recipient").build();
        actor = User.builder().id(2L).username("actor").build();
        stranger = User.builder().id(3L).username("stranger").build();
    }

    @Test
    void markAsReadRejectsNonRecipientWithUnauthorizedException() {
        Notification notification = Notification.builder()
                .id(50L)
                .recipient(recipient)
                .actor(actor)
                .isRead(false)
                .build();
        when(notificationRepository.findById(50L)).thenReturn(Optional.of(notification));

        assertThatThrownBy(() -> service.markAsRead(50L, stranger.getId()))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("không có quyền");

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void createNotificationSafeSwallowsPersistenceExceptions() {
        when(notificationRepository.save(any(Notification.class)))
                .thenThrow(new RuntimeException("DB connection glitch"));

        assertThatCode(() -> service.createNotificationSafe(
                recipient,
                actor,
                null,
                null,
                NotificationType.NEW_FOLLOWER,
                "Actor đã theo dõi bạn"
        )).doesNotThrowAnyException();
    }
}
