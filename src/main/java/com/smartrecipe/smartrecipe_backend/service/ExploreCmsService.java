package com.smartrecipe.smartrecipe_backend.service;

import com.smartrecipe.smartrecipe_backend.dto.request.EditorialStoryRequest;
import com.smartrecipe.smartrecipe_backend.dto.request.ExploreSiteConfigRequest;
import com.smartrecipe.smartrecipe_backend.dto.request.ExploreSpotlightRequest;
import com.smartrecipe.smartrecipe_backend.dto.response.ExploreCmsResponse;

public interface ExploreCmsService {

    ExploreCmsResponse getPublicExploreCms();

    ExploreCmsResponse getAdminExploreCms();

    ExploreCmsResponse updateSiteConfig(ExploreSiteConfigRequest request);

    ExploreCmsResponse updateSpotlightConfig(ExploreSpotlightRequest request);

    ExploreCmsResponse.EditorialStoryDto createStory(EditorialStoryRequest request);

    ExploreCmsResponse.EditorialStoryDto updateStory(Long id, EditorialStoryRequest request);

    ExploreCmsResponse.EditorialStoryDto activateStory(Long id);

    void deleteStory(Long id);
}
