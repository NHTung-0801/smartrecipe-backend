package com.smartrecipe.smartrecipe_backend.controller;

import com.smartrecipe.smartrecipe_backend.dto.response.ApiResponse;
import com.smartrecipe.smartrecipe_backend.dto.response.ExploreCmsResponse;
import com.smartrecipe.smartrecipe_backend.service.ExploreCmsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public/explore-cms")
@RequiredArgsConstructor
public class PublicExploreController {

    private final ExploreCmsService exploreCmsService;

    @GetMapping
    public ResponseEntity<ApiResponse<ExploreCmsResponse>> getExploreCms() {
        return ResponseEntity.ok(ApiResponse.success(
                exploreCmsService.getPublicExploreCms(),
                "Lấy dữ liệu trang Khám phá thành công"
        ));
    }
}
