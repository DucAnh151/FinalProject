package vn.pam.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import vn.pam.core.app.file.model.ImageUploadSdo;
import vn.pam.core.app.file.service.FileStorageService;

@RestController
@RequestMapping("/api/files")
@Tag(name = "File", description = "Upload ảnh (avatar, logo, khiếu nại...)")
@RequiredArgsConstructor
public class FileController {

    private final FileStorageService fileStorageService;

    // POST /api/files/images  (multipart, field "file")
    @PostMapping(value = "/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload ảnh PNG/JPEG/WebP ≤ 2 MB, trả đường dẫn /uploads/...")
    public ResponseEntity<ImageUploadSdo> uploadImage(@RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED).body(new ImageUploadSdo(fileStorageService.storeImage(file)));
    }
}
