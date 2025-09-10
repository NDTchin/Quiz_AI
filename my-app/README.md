# my-app

Hướng dẫn cài đặt và sử dụng ứng dụng Laravel `my-app` (thư mục `my-app`).

**Tóm tắt**

- Đây là một dự án Laravel chứa các model, migration, seeder, và giao diện quản trị Filament. Tệp nguồn nằm trong thư mục `app/`.

**Yêu cầu trước khi cài đặt**

- PHP >= 8.0
- Composer
- Node.js >= 16 và `npm` hoặc `yarn`
- Cơ sở dữ liệu (MySQL, MariaDB, SQLite, ...)

**Bước 1 — Chuẩn bị mã nguồn**

```
cd D:\QuizAI
cd my-app
git pull origin <branch>   # nếu cần cập nhật từ remote
```

**Bước 2 — Sao chép biến môi trường**

```
cp .env.example .env
```

Chỉnh sửa `.env` để cấu hình `DB_*`, `APP_URL`, `MAIL_*` và các biến môi trường khác.

**Bước 3 — Cài đặt phụ thuộc**

```
composer install
npm install
```

Nếu bạn dùng `yarn`:

```
yarn
```

**Bước 4 — Thiết lập ứng dụng**

```
php artisan key:generate
php artisan migrate --seed
php artisan storage:link
```

Ghi chú:
- `php artisan migrate --seed` sẽ chạy migrations và seeders; trong repository có `AdminUserSeeder` để tạo tài khoản admin mẫu.
- Nếu gặp lỗi quyền ghi trên Windows, đảm bảo PHP có quyền ghi vào `storage/` và `bootstrap/cache`.

**Bước 5 — Chạy ứng dụng (phát triển)**

Mở hai terminal song song: một terminal chạy Laravel server, một terminal chạy Vite/watch:

```
php artisan serve --host=127.0.0.1 --port=8000
npm run dev
```

Truy cập: `http://127.0.0.1:8000`

**Chạy test**

```
php artisan test
vendor\\bin\\phpunit
```

**Build cho production**

```
composer install --optimize-autoloader --no-dev
npm run build
```

Cấu hình server (Nginx/Apache) để trỏ tới thư mục `public/`.

**Các lệnh hữu ích**

- Tạo migration/model/controller: `php artisan make:model Name -mcr`
- Chạy seeder cụ thể: `php artisan db:seed --class=AdminUserSeeder`
- Queue worker: `php artisan queue:work`
- Tự động chạy lịch (cron): `* * * * * cd /path/to/project && php artisan schedule:run >> /dev/null 2>&1`

**Filament Admin**

Ứng dụng có Filament admin panel (thư mục `app/Filament`). Nếu `AdminUserSeeder` đã chạy thì tài khoản admin mặc định sẽ được tạo — kiểm tra trong `database/seeders` để xem chi tiết.

**Lưu ý triển khai**

- Đặt `APP_ENV=production` và `APP_DEBUG=false` trong `.env` khi deploy.
- Đảm bảo quyền ghi cho `storage/` và `bootstrap/cache`.
- Tối ưu hoá autoloader: `composer dump-autoload -o`.

**Hỗ trợ & đóng góp**

- Muốn tôi bổ sung Dockerfile, hướng dẫn cấu hình MySQL cụ thể, hoặc script Windows PowerShell để tự động hoá các bước không? Mình có thể thêm nếu bạn muốn.

---

© Project
