---
name: search-first
description: Quy trình "tìm trước, viết sau" — tìm tool, library, pattern đã có trước khi viết code mới. Dùng khi bắt đầu feature, thêm dependency, hoặc tạo utility/abstraction mới.
---

# Search First — Tìm trước, viết sau

Hệ thống hoá workflow "tìm giải pháp có sẵn trước khi tự code".

## Trigger

- Bắt đầu feature mới mà có thể đã có giải pháp sẵn.
- Cần thêm dependency / integration.
- User yêu cầu "thêm chức năng X" và bạn định viết code mới.
- Trước khi tạo utility / helper / abstraction mới.

## Quy trình

```
┌─────────────────────────────────────────────┐
│ 1. PHÂN TÍCH NHU CẦU                        │
│    Xác định chức năng cần                    │
│    Ràng buộc về ngôn ngữ / framework         │
├─────────────────────────────────────────────┤
│ 2. TÌM SONG SONG                            │
│    ┌──────────┐ ┌──────────┐ ┌──────────┐   │
│    │ Repo nội │ │  npm /   │ │ GitHub / │   │
│    │   bộ     │ │  Maven   │ │  Web     │   │
│    └──────────┘ └──────────┘ └──────────┘   │
├─────────────────────────────────────────────┤
│ 3. ĐÁNH GIÁ                                 │
│    Cho điểm: chức năng, maintain,            │
│    cộng đồng, doc, license, dependency       │
├─────────────────────────────────────────────┤
│ 4. QUYẾT ĐỊNH                               │
│    ┌─────────┐  ┌──────────┐  ┌─────────┐    │
│    │ Adopt   │  │ Extend   │  │ Build   │    │
│    │ as-is   │  │ /Wrap    │  │ Custom  │    │
│    └─────────┘  └──────────┘  └─────────┘    │
├─────────────────────────────────────────────┤
│ 5. TRIỂN KHAI                               │
│    Cài package / Cấu hình MCP /              │
│    Viết code custom tối thiểu                │
└─────────────────────────────────────────────┘
```

## Ma trận quyết định

| Tín hiệu | Hành động |
|----------|-----------|
| Khớp đúng, được maintain tốt, license MIT/Apache | **Adopt** — cài và dùng trực tiếp |
| Khớp một phần, nền tốt | **Extend** — cài + viết wrapper mỏng |
| Nhiều cái khớp yếu | **Compose** — kết hợp 2-3 package nhỏ |
| Không có gì phù hợp | **Build** — tự code, dựa trên kết quả nghiên cứu |

## Cách dùng

### Quick mode (inline)

Trước khi viết utility hay thêm chức năng, tự hỏi:

0. Repo này đã có chưa? → `grep` trong `source_code/backend/pamGeneral/src/main/java/vn/pam/` (`common/util`, `core/app/*/service`), `source_code/backend/pamApp/`, `source_code/frontend/src/` trước.
1. Spring Boot / thư viện đã có sẵn tính năng chưa? (Spring Security, Spring Data JPA, Jackson, `@Scheduled`...) → dùng trước khi thêm lib.
2. Vấn đề phổ biến không? → search Maven Central (backend) / npm (frontend).
3. Có MCP server cho việc này không? → check `~/.claude/settings.json`.
4. Có skill nào cho việc này không? → check `.claude/skills/` và `~/.claude/skills/`.
5. Có template GitHub nào không? → search code GitHub trước khi tự viết.

### Full mode (dùng agent researcher)

Cho chức năng phức tạp, khởi chạy agent:

```
Task(subagent_type="general-purpose", prompt="
  Tìm tool có sẵn cho: [MÔ TẢ]
  Ngôn ngữ/framework: [LANG]
  Ràng buộc: [GÌ]

  Tìm ở: Maven Central/npm/MCP/skill/GitHub
  Trả: so sánh có cấu trúc + đề xuất
")
```

## Shortcut theo nhóm

### Tooling phát triển
- Lint → frontend `eslint`, backend Checkstyle/Spotless (dự án chưa cài — hỏi user trước khi thêm)
- Format → `prettier` (frontend)
- Test → backend `spring-boot-starter-test` (JUnit 5 + Mockito + AssertJ), frontend `vitest` (chưa cài — hỏi user)
- Pre-commit → `husky`, `lint-staged`

### Data & API
- HTTP client frontend → `axios` (đã có, dùng qua `utils/http/axios.js`)
- Validation backend → viết tay trong service + `BusinessException` theo pattern hiện có; `spring-boot-starter-validation` (`@Valid`) chỉ khi user đồng ý (đổi format lỗi)
- Persistence → Spring Data JPA (đã có); không thêm MyBatis/jOOQ/ORM khác
- Mapping entity → Sdo → mapper `@Component` viết tay; không thêm MapStruct
- Rate limit → `bucket4j` (chưa có — hỏi user)
- QR code → `qrcode` (frontend, đã có)

### Xử lý nội dung
- Markdown → `remark`, `markdown-it`
- Excel/CSV → `xlsx`
- PDF → `pdf-lib`

## Ví dụ

### Ví dụ 1: "Thêm check link chết trong markdown"
```
Cần: kiểm tra link gãy trong file markdown
Tìm: npm "markdown dead link checker"
Tìm thấy: textlint-rule-no-dead-link (9/10)
Hành động: ADOPT — npm install textlint-rule-no-dead-link
Kết quả: 0 dòng code custom, giải pháp đã được kiểm chứng
```

### Ví dụ 2: "Thêm HTTP client có retry"
```
Cần: HTTP client resilient có retry, timeout
Tìm: npm "http retry"
Tìm thấy: axios-retry (tương thích axios đã dùng)
Hành động: ADOPT — dùng trực tiếp với cấu hình retry
Kết quả: 0 dòng code custom, lib đã được production-tested
```

### Ví dụ 3: "Validate file config theo schema"
```
Cần: validate file config dự án theo schema
Tìm: npm "config linter schema"
Tìm thấy: ajv-cli (8/10)
Hành động: ADOPT + EXTEND — cài ajv-cli, viết schema riêng
Kết quả: 1 package + 1 schema, 0 logic validate custom
```

## Anti-pattern

- **Nhảy thẳng vào code**: viết util mà không check đã có chưa.
- **Bỏ qua MCP**: không kiểm tra MCP server có sẵn cho task không.
- **Wrap quá đà**: bọc lib quá kín đến mức mất hết lợi ích.
- **Phình dependency**: cài lib khổng lồ chỉ để dùng 1 chức năng nhỏ.

## Ràng buộc riêng của Pam Travel

**KHÔNG tự thêm, phải hỏi user trước:**
- UI framework (Tailwind, Ant Design, Element, Bootstrap) — dự án cố ý dùng vanilla CSS.
- TypeScript cho frontend.
- Persistence/ORM khác Spring Data JPA; MapStruct; Flyway/Liquibase; state library khác Pinia.
- Test framework (kéo theo dependency + thư mục test + config).

**Ưu tiên tuyệt đối:** dùng lại cái đã có — backend: Spring Boot starter (web, data-jpa, security), jjwt, springdoc, Lombok, `BCryptPasswordEncoder`, tiện ích `common/util`; frontend: `axios`, `pinia`, `vue-router`, `qrcode`. Phần lớn nhu cầu giải quyết được bằng chúng.

**Cài đúng chỗ:** backend → khai version ở parent `source_code/backend/pom.xml`, artifact ở `pamGeneral/pom.xml` (nghiệp vụ) hoặc `pamApp/pom.xml` (chạy app); UI → `cd source_code/frontend; npm install <pkg>`. Xem `dependency-hygiene.md`.

Thêm dependency làm `pom.xml` / `package-lock.json` đổi → nêu rõ trong báo cáo.
