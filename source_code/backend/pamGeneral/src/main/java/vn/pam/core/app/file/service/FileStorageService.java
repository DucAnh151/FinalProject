package vn.pam.core.app.file.service;

import org.springframework.web.multipart.MultipartFile;

public interface FileStorageService {

    /**
     * Lưu ảnh upload vào UPLOAD_DIR/yyyy/MM/uuid.ext; chỉ PNG/JPEG/WebP ≤ 2 MB (kiểm magic bytes).
     * Trả về đường dẫn /uploads/yyyy/MM/uuid.ext.
     */
    String storeImage(MultipartFile file);

    /** Lưu ảnh từ mảng byte (dùng khi chuyển ảnh base64 cũ); không giới hạn dung lượng. */
    String storeImageBytes(byte[] data);
}
