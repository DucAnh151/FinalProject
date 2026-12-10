# Quy tắc về Dependency

Dự án có **2 nơi khai báo dependency**: Maven (backend, `source_code/backend/pom.xml` + `pamGeneral/pom.xml` + `pamApp/pom.xml`) và npm (frontend, `source_code/frontend/package.json`). Không còn `package.json` ở gốc repo.

## Backend (`source_code/backend`)

Parent `pom.xml` (`vn.pam:pam-travel-ws`) kế thừa `spring-boot-starter-parent` và quản lý version qua `<properties>` + `<dependencyManagement>`.

| Dependency | Version | Module | Ghi chú |
|---|---|---|---|
| `spring-boot-starter-parent` | 3.4.11 | parent | Quyết định version Spring, Hibernate, Jackson, MariaDB driver... Không nâng lên 4.x khi chưa hỏi user |
| Java | 21 (`<java.version>`) | parent | Build cần JDK 21; máy mặc định JDK 17 → đặt `JAVA_HOME` |
| `spring-boot-starter-web`, `-data-jpa`, `-security` | theo Boot | pamGeneral | |
| `jjwt-api/impl/jackson` | 0.12.6 (`jjwt.version`) | pamGeneral | 3 artifact phải **cùng version** |
| `lombok` | theo Boot | pamGeneral | Khai báo cả trong `annotationProcessorPaths` của compiler plugin |
| `springdoc-openapi-starter-webmvc-ui` | 2.8.6 (`springdoc.version`) | pamApp | Phải khớp Spring Boot 3.4 |
| `org.mariadb.jdbc:mariadb-java-client` | theo Boot (3.4.x) | pamApp | Thay `postgresql` từ 2026-12-09 (QĐ-11) |

- Version mới khai báo ở `<properties>` / `<dependencyManagement>` của **parent**, module con chỉ khai `groupId` + `artifactId`.
- Entity/service/repo cần lib → thêm vào `pamGeneral/pom.xml`; chỉ phục vụ chạy app/controller → `pamApp/pom.xml`.
- `.mvn/maven.config` ép `--settings=.mvn/settings.xml` (Maven Central) để không bị `~/.m2/settings.xml` của máy công ty chuyển hướng repo nội bộ. Đừng xoá.
- **Không có** test dependency/`src/test`, không lint plugin (Checkstyle/Spotless). Đừng gọi `mvn test` rồi báo "test pass".

## Frontend (`source_code/frontend/package.json`)

| Package | Version | Ghi chú |
|---|---|---|
| `vue` | ^3.5.34 | Composition API, `<script setup>` |
| `vite` | ^8.0.12 | Vite 8 — plugin cũ (v4/v5) không tương thích |
| `@vitejs/plugin-vue` | ^6.0.6 | Phải khớp major với Vite |
| `pinia` | ^3.0.4 | Pinia 3 (Vue 3) |
| `vue-router` | ^4.6.4 | |
| `axios` | ^1.17.0 | Chỉ dùng qua `utils/http/axios.js` |
| `qrcode` | ^1.5.4 | Sinh QR vé tại trình duyệt (`components/TicketQr`, L-05 đã sửa) |

Scripts: `dev`, `build`, `preview`. **Không có** `test`/`lint`.

## Khi thêm dependency mới

1. Repo đã có cách giải quyết chưa? `grep` trong `pamGeneral/.../common/util`, các service, `source_code/frontend/src/` trước (skill `search-first`).
2. Dependency đã có sẵn (trực tiếp hoặc qua Spring Boot starter) chưa? Ưu tiên dùng cái có sẵn.
3. Còn được maintain (release < 12 tháng, không CVE nghiêm trọng), tương thích Spring Boot 3.4 / Java 21 hoặc Vite 8?
4. Đặt đúng chỗ: backend → `pom.xml` (version ở parent); UI → `cd source_code/frontend; npm install <pkg>`.
5. `package-lock.json` hoặc `pom.xml` đổi → nói rõ với user trong báo cáo.

**KHÔNG tự ý thêm:** UI framework (Tailwind/Ant/Element), TypeScript, state library khác Pinia, ORM/persistence khác Spring Data JPA (MyBatis, jOOQ...), MapStruct, Flyway/Liquibase (schema do user chạy SQL tay), framework test. Những thứ này đổi kiến trúc → phải hỏi user trước.

## Khi Vite dep-scan fail

Triệu chứng: `npm run dev` treo, hoặc "Failed to scan for dependencies from entries" / "Missing specifier" / "could not be resolved".

Nguyên nhân thường gặp:
1. **Import thừa** do IDE auto-import vào path không tồn tại → xoá import.
2. **Sai path alias** — `@/...` trỏ tới file không tồn tại sau khi đổi cấu trúc thư mục.
3. **Sai path sau khi nâng major** — thư viện đổi cấu trúc `exports` → tra `node_modules/<pkg>/package.json`, sửa path import.
4. **Cache `.vite` cũ** → xoá `source_code/frontend/node_modules/.vite` rồi `npm run dev`.

Chi tiết: skill `fix-vite-deps`, agent `vite-build-doctor`.

## Phiên bản runtime

- **JDK 21** cho backend (`C:\Program Files\Java\jdk-21.0.11`). Build bằng JDK 17 → lỗi `release version 21 not supported`.
- Maven 3.9+.
- Node LTS (≥ 18) cho frontend.
