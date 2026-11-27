package com.smartrecipe.smartrecipe_backend.controller;

import com.smartrecipe.smartrecipe_backend.dto.request.EditorialStoryRequest;
import com.smartrecipe.smartrecipe_backend.dto.request.ExploreSiteConfigRequest;
import com.smartrecipe.smartrecipe_backend.dto.request.ExploreSpotlightRequest;
import com.smartrecipe.smartrecipe_backend.dto.response.ApiResponse;
import com.smartrecipe.smartrecipe_backend.dto.response.ExploreCmsResponse;
import com.smartrecipe.smartrecipe_backend.dto.response.ExploreCmsResponse.EditorialStoryDto;
import com.smartrecipe.smartrecipe_backend.exception.BadRequestException;
import com.smartrecipe.smartrecipe_backend.service.CloudinaryService;
import com.smartrecipe.smartrecipe_backend.service.ExploreCmsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/explore-cms")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminExploreCmsController {

    private final ExploreCmsService exploreCmsService;
    private final CloudinaryService cloudinaryService;

    @GetMapping
    public ResponseEntity<ApiResponse<ExploreCmsResponse>> getAdminExploreCms() {
        return ResponseEntity.ok(ApiResponse.success(
                exploreCmsService.getAdminExploreCms(),
                "Lấy cấu hình CMS trang Khám phá thành công"
        ));
    }

    @PutMapping("/site-config")
    public ResponseEntity<ApiResponse<ExploreCmsResponse>> updateSiteConfig(
            @Valid @RequestBody ExploreSiteConfigRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                exploreCmsService.updateSiteConfig(request),
                "Đã cập nhật cấu hình Hero & Bố cục trang Khám phá"
        ));
    }

    @PutMapping("/spotlight")
    public ResponseEntity<ApiResponse<ExploreCmsResponse>> updateSpotlight(
            @Valid @RequestBody ExploreSpotlightRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                exploreCmsService.updateSpotlightConfig(request),
                "Đã cập nhật danh sách Món Tâm điểm"
        ));
    }

    @PostMapping("/stories")
    public ResponseEntity<ApiResponse<EditorialStoryDto>> createStory(
            @Valid @RequestBody EditorialStoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
                exploreCmsService.createStory(request),
                "Đã tạo bài viết Góc Bếp Trưởng"
        ));
    }

    @PutMapping("/stories/{id}")
    public ResponseEntity<ApiResponse<EditorialStoryDto>> updateStory(
            @PathVariable Long id,
            @Valid @RequestBody EditorialStoryRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                exploreCmsService.updateStory(id, request),
                "Đã cập nhật bài viết Góc Bếp Trưởng"
        ));
    }

    @PatchMapping("/stories/{id}/activate")
    public ResponseEntity<ApiResponse<EditorialStoryDto>> activateStory(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(
                exploreCmsService.activateStory(id),
                "Đã kích hoạt bài viết hiển thị trên trang Khám phá"
        ));
    }

    @DeleteMapping("/stories/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteStory(@PathVariable Long id) {
        exploreCmsService.deleteStory(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Đã xóa bài viết"));
    }

    @PostMapping(value = "/upload-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<Map<String, String>>> uploadCoverImage(
            @RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Vui lòng chọn file ảnh hợp lệ");
        }
        String imageUrl = cloudinaryService.uploadImage(file, "smartrecipe/explore");
        return ResponseEntity.ok(ApiResponse.success(
                Map.of("imageUrl", imageUrl),
                "Tải ảnh bìa thành công"
        ));
    }
}
