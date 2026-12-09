# ============================================================
# Pam Travel — Chuyển DỮ LIỆU CŨ từ PostgreSQL sang MariaDB
#
# Script này CHỈ ĐỌC PostgreSQL (pg_dump --data-only) rồi sinh ra 1 file .sql
# theo cú pháp MariaDB. KHÔNG ghi vào DB nào. Bạn tự chạy file sinh ra vào MariaDB.
#
#   1. Đọc 21 bảng của DB PostgreSQL cũ (bỏ qua bảng lạ như _prisma_migrations).
#   2. Bỏ các dòng riêng của PostgreSQL (SET ..., SELECT pg_catalog.setval, \restrict).
#   3. Đổi mọi giá trị TIMESTAMPTZ ('2026-06-20 08:00:00+07') sang giờ UTC không offset
#      ('2026-06-20 01:00:00') — quy ước cột DATETIME(6) của bản MariaDB.
#   4. Bọc đầu/cuối: tắt kiểm FK, TRUNCATE 21 bảng đích, NO_BACKSLASH_ESCAPES
#      (chuỗi của pg_dump coi "\" là ký tự thường).
#
# Cách dùng (PowerShell, tại source_code\sql):
#   $env:PGPASSWORD = "<mật khẩu postgres>"
#   .\DML\02_chuyen_du_lieu_tu_postgres.ps1 -PgUser postgres -PgDb pam_travel
#   → sinh DML\pam_travel_du_lieu_cu.mariadb.sql (chứa dữ liệu thật — đã có trong .gitignore, đừng commit).
# Nếu PowerShell chặn script: Set-ExecutionPolicy -Scope Process Bypass
# ============================================================

param(
    [string]$PgHost = "localhost",
    [int]$PgPort = 5432,
    [string]$PgUser = "postgres",
    [string]$PgDb = "pam_travel",
    [string]$OutFile = (Join-Path $PSScriptRoot "pam_travel_du_lieu_cu.mariadb.sql")
)

$ErrorActionPreference = "Stop"

$tables = @(
    "provinces", "operators", "vehicle_types", "users", "vehicles", "seats",
    "routes", "route_stops", "trips", "trip_seat_status", "bookings", "booking_seats",
    "payments", "refunds", "tickets", "reviews", "notifications", "wallet_transactions",
    "banners", "popular_routes", "faqs"
)

$rawFile = [System.IO.Path]::GetTempFileName()
$tableArgs = $tables | ForEach-Object { "--table=public.$_" }

Write-Host "Đang đọc dữ liệu từ PostgreSQL $PgHost`:$PgPort/$PgDb ..."
$env:PGCLIENTENCODING = "UTF8"
& pg_dump -h $PgHost -p $PgPort -U $PgUser -d $PgDb `
    --data-only --column-inserts --no-owner --no-privileges --encoding=UTF8 `
    @tableArgs -f $rawFile
if ($LASTEXITCODE -ne 0) { throw "pg_dump lỗi (mã $LASTEXITCODE). Kiểm tra mật khẩu / tên DB." }

$utf8 = New-Object System.Text.UTF8Encoding($false)
$text = [System.IO.File]::ReadAllText($rawFile, $utf8)
Remove-Item $rawFile

# Bỏ dòng cấu hình riêng của PostgreSQL
$lines = $text -split "`r?`n" | Where-Object {
    $_ -notmatch '^SET ' -and $_ -notmatch '^SELECT pg_catalog\.' -and $_ -notmatch '^\\'
}
$text = $lines -join "`n"

# public.bang → bang ; cột row_number là từ khoá MariaDB → quote
$text = $text -replace 'INSERT INTO public\.', 'INSERT INTO '
$text = $text -replace '\brow_number\b(?=[,)])', '`row_number`'

# TIMESTAMPTZ có offset → DATETIME UTC
$tsPattern = "'(\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}(?:\.\d{1,6})?)([+-]\d{2}(?::?\d{2})?)'"
$converted = 0
$text = [regex]::Replace($text, $tsPattern, {
    param($m)
    $offset = $m.Groups[2].Value
    if ($offset.Length -eq 3) { $offset += ":00" }
    elseif ($offset -notmatch ':') { $offset = $offset.Insert(3, ":") }
    $dto = [DateTimeOffset]::Parse("$($m.Groups[1].Value)$offset", [Globalization.CultureInfo]::InvariantCulture)
    $script:converted++
    "'" + $dto.UtcDateTime.ToString("yyyy-MM-dd HH:mm:ss.ffffff", [Globalization.CultureInfo]::InvariantCulture) + "'"
})

$truncate = ($tables | ForEach-Object { "TRUNCATE TABLE ``$_``;" }) -join "`n"
$header = @"
-- ============================================================
-- Pam Travel — DỮ LIỆU CŨ chuyển từ PostgreSQL ($PgDb) sang MariaDB
-- Sinh tự động bởi DML/02_chuyen_du_lieu_tu_postgres.ps1 lúc $(Get-Date -Format 'yyyy-MM-dd HH:mm')
-- ⚠️ TRUNCATE 21 bảng đích rồi nạp lại toàn bộ dữ liệu cũ (giữ nguyên id).
-- Thời gian đã đổi sang UTC. Chạy SAU DDL/01 → 03, THAY CHO DML/01_seed_data.sql.
-- ============================================================

SET NAMES utf8mb4;
SET SESSION sql_mode = CONCAT(@@SESSION.sql_mode, ',NO_BACKSLASH_ESCAPES');
SET FOREIGN_KEY_CHECKS = 0;
$truncate

"@
$footer = "`n`nSET FOREIGN_KEY_CHECKS = 1;`n"

[System.IO.File]::WriteAllText($OutFile, $header + $text.Trim() + $footer, $utf8)

$insertCount = ([regex]::Matches($text, '(?m)^INSERT INTO ')).Count
Write-Host "Xong: $insertCount dòng INSERT, $converted giá trị thời gian đã đổi sang UTC."
Write-Host "File: $OutFile"
