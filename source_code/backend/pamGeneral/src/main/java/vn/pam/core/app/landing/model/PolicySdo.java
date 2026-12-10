package vn.pam.core.app.landing.model;

import java.time.Instant;

/** Mục Quy định; {@code content} là văn bản thuần — client hiển thị giữ xuống dòng, không render HTML. */
public record PolicySdo(String slug, String title, String content, Instant updatedAt) {
}
