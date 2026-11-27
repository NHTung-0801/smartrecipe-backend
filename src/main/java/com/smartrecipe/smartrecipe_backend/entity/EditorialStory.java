package com.smartrecipe.smartrecipe_backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "editorial_stories")
public class EditorialStory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "category_label", length = 160)
    private String categoryLabel;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String excerpt;

    @Column(columnDefinition = "TEXT")
    private String quote;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String content;

    @Column(name = "tip_title", length = 160)
    private String tipTitle;

    @Column(name = "tip_content", columnDefinition = "TEXT")
    private String tipContent;

    @Column(name = "author_name", length = 120)
    private String authorName;

    @Column(name = "author_role", length = 160)
    private String authorRole;

    @Column(name = "read_minutes")
    private Integer readMinutes;

    @Column(name = "skill_level", length = 80)
    private String skillLevel;

    @Column(name = "cover_image_url", length = 500)
    private String coverImageUrl;

    @Builder.Default
    @Column(name = "is_active", nullable = false)
    private Boolean isActive = false;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
