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

    /**
     * Xoá file ảnh cũ khi người dùng thay ảnh khác. Chỉ xoá đường dẫn dạng {@code /uploads/yyyy/MM/uuid.ext};
     * null, ảnh tĩnh {@code /images/...} hay giá trị lạ đều bỏ qua. Không ném lỗi nếu file đã mất.
     */
    void deleteImage(String path);

    /**
     * Như {@link #deleteImage(String)} nhưng chỉ xoá sau khi transaction hiện tại commit — rollback thì
     * DB giữ đường dẫn cũ và file vẫn còn. Ngoài transaction thì xoá ngay.
     */
    void deleteImageAfterCommit(String path);
}
