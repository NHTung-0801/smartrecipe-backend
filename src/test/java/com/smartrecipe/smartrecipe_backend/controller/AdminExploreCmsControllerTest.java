package com.smartrecipe.smartrecipe_backend.controller;

import com.smartrecipe.smartrecipe_backend.dto.request.EditorialStoryRequest;
import com.smartrecipe.smartrecipe_backend.dto.request.ExploreSiteConfigRequest;
import com.smartrecipe.smartrecipe_backend.dto.request.ExploreSpotlightRequest;
import com.smartrecipe.smartrecipe_backend.service.impl.ExploreCmsServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

class AdminExploreCmsControllerTest {

    @Test
    void adminExploreCmsControllerRequiresAdminRole() {
        PreAuthorize preAuthorize = AdminExploreCmsController.class.getAnnotation(PreAuthorize.class);
        assertThat(preAuthorize).isNotNull();
        assertThat(preAuthorize.value()).isEqualTo("hasRole('ADMIN')");
    }

    @Test
    void exploreCmsPublicReadIsCachedAndMutationsEvictCache() throws NoSuchMethodException {
        Method publicRead = ExploreCmsServiceImpl.class.getMethod("getPublicExploreCms");
        Cacheable cacheable = publicRead.getAnnotation(Cacheable.class);
        assertThat(cacheable).isNotNull();
        assertThat(cacheable.value()).containsExactly("explore_cms");

        Method[] mutations = new Method[]{
                ExploreCmsServiceImpl.class.getMethod("updateSiteConfig", ExploreSiteConfigRequest.class),
                ExploreCmsServiceImpl.class.getMethod("updateSpotlightConfig", ExploreSpotlightRequest.class),
                ExploreCmsServiceImpl.class.getMethod("createStory", EditorialStoryRequest.class),
                ExploreCmsServiceImpl.class.getMethod("updateStory", Long.class, EditorialStoryRequest.class),
                ExploreCmsServiceImpl.class.getMethod("activateStory", Long.class),
                ExploreCmsServiceImpl.class.getMethod("deleteStory", Long.class),
        };

        for (Method m : mutations) {
            CacheEvict evict = m.getAnnotation(CacheEvict.class);
            assertThat(evict).as("Expected @CacheEvict on %s", m.getName()).isNotNull();
            assertThat(evict.value()).containsExactly("explore_cms");
            assertThat(evict.allEntries()).isTrue();
        }
    }
}
