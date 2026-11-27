package com.smartrecipe.smartrecipe_backend.dto.request;

import com.smartrecipe.smartrecipe_backend.dto.response.ExploreCmsResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExploreSiteConfigRequest {

    private ExploreCmsResponse.HeroConfigDto heroConfig;
    private ExploreCmsResponse.LayoutFlagsDto layoutFlags;
}
