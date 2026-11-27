package com.smartrecipe.smartrecipe_backend.repository;

import com.smartrecipe.smartrecipe_backend.entity.EditorialStory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EditorialStoryRepository extends JpaRepository<EditorialStory, Long> {

    Optional<EditorialStory> findFirstByIsActiveTrueOrderByUpdatedAtDesc();

    List<EditorialStory> findAllByOrderByIsActiveDescUpdatedAtDesc();

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE EditorialStory e SET e.isActive = false WHERE e.isActive = true")
    void deactivateAll();
}
