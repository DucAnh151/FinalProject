package vn.pam.core.app.file.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import vn.pam.common.constant.BusinessRule;
import vn.pam.common.exception.BusinessException;
import vn.pam.common.util.DateUtil;
import vn.pam.common.util.ImageFileUtil;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.util.UUID;

@Slf4j
@Service
public class FileStorageServiceImpl implements FileStorageService {

    /** Tiền tố URL phục vụ ảnh (UploadResourceConfig map /uploads/** vào UPLOAD_DIR). */
    private static final String URL_PREFIX = "/uploads/";

    private final Path root;

    public FileStorageServiceImpl(@Value("${pam.upload.dir}") String uploadDir) {
        this.root = Path.of(uploadDir).toAbsolutePath().normalize();
    }

    @Override
    public String storeImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw BusinessException.badRequest("Vui lòng chọn ảnh");
        }
        if (file.getSize() > BusinessRule.IMAGE_UPLOAD_MAX_BYTES) {
            throw BusinessException.badRequest("Ảnh vượt quá dung lượng cho phép (tối đa 2 MB)");
        }
        try {
            return storeImageBytes(file.getBytes());
        } catch (IOException e) {
            log.error("[FileStorage] Không đọc được file upload: {}", e.getMessage());
            throw BusinessException.badRequest("Không đọc được ảnh");
        }
    }

    @Override
    public String storeImageBytes(byte[] data) {
        // Loại file quyết định bởi nội dung, không theo Content-Type/đuôi tên file client gửi
        String ext = ImageFileUtil.extensionOf(data);
        if (ext == null) {
            throw BusinessException.badRequest("Ảnh phải là PNG, JPEG hoặc WebP");
        }
        LocalDate today = LocalDate.now(DateUtil.VN_ZONE);
        String year = String.valueOf(today.getYear());
        String month = String.format("%02d", today.getMonthValue());
        // Tên file do server sinh → không có path traversal từ tên client
        String name = UUID.randomUUID() + "." + ext;
        try {
            Path dir = root.resolve(year).resolve(month);
            Files.createDirectories(dir);
            Files.write(dir.resolve(name), data, StandardOpenOption.CREATE_NEW);
        } catch (IOException e) {
            throw new UncheckedIOException("Không ghi được file ảnh", e);
        }
        return URL_PREFIX + year + "/" + month + "/" + name;
    }

    @Override
    public void deleteImageAfterCommit(String path) {
        if (!ImageFileUtil.isUploadPath(path)) {
            return;
        }
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            deleteImage(path);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                deleteImage(path);
            }
        });
    }

    @Override
    public void deleteImage(String path) {
        // Chỉ ảnh upload mới xoá; /images/... là ảnh tĩnh của frontend, không nằm trong UPLOAD_DIR
        if (!ImageFileUtil.isUploadPath(path)) {
            return;
        }
        Path file = root.resolve(path.trim().substring(URL_PREFIX.length())).normalize();
        // Chặn ghi/xoá ra ngoài UPLOAD_DIR (tên file là UUID do server sinh nên chỉ là lớp phòng thủ)
        if (!file.startsWith(root)) {
            return;
        }
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            // Xoá ảnh cũ thất bại không được làm hỏng thao tác của người dùng — chỉ còn file thừa
            log.warn("[FileStorage] Không xoá được ảnh cũ {}: {}", path, e.getMessage());
        }
    }
}
