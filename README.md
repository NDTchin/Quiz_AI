# QuizAI

<div align="center">

### Nền tảng tạo và chơi quiz với AI

Tạo quiz thủ công, sinh quiz từ chủ đề hoặc tài liệu, tham gia phòng chơi theo thời gian thực, xem leaderboard và quản trị dữ liệu qua admin dashboard.

</div>

---

## Tổng quan

**QuizAI** là một project full-stack gồm 3 phần chính:

- `client`: ứng dụng người dùng viết bằng **React + TypeScript**
- `backend`: REST API viết bằng **Spring Boot**
- `my-app`: trang quản trị viết bằng **Laravel + Filament**

Project hướng tới trải nghiệm tạo quiz nhanh và linh hoạt:

- Tạo quiz thủ công
- Sinh quiz bằng AI từ nội dung nhập vào
- Upload file để AI trích nội dung và tạo quiz tự động
- Chia sẻ quiz để người khác tham gia
- Chơi theo phòng, theo dõi điểm số và kết quả cuối
- Quản trị người dùng, quiz, category và thống kê trong admin panel

---

## Điểm nổi bật

- **AI quiz generation**: tạo bộ câu hỏi từ chủ đề hoặc nội dung văn bản
- **File-to-quiz workflow**: upload `PDF`, `DOC`, `DOCX`, `TXT` để sinh quiz
- **Realtime game flow**: join room, waiting room, play, leaderboard, final results
- **Auth & OTP**: đăng ký, đăng nhập, xác thực OTP
- **Export quiz**: hỗ trợ xuất quiz ra `PDF` và `Word`
- **Admin dashboard**: quản trị nội dung bằng Filament

---

## Kiến trúc

```text
client (React + TypeScript)
        |
        v
backend (Spring Boot REST API)
        |
        +-- MySQL
        +-- OpenAI / AI generation
        +-- Optional embedding service
        |
        v
my-app (Laravel + Filament Admin)
```

### Vai trò từng service

#### 1. `client`

Frontend cho người chơi và người tạo quiz:

- Trang chủ
- Đăng nhập / đăng ký / OTP
- Tạo quiz thủ công
- Generate quiz bằng AI
- Upload file tạo quiz
- Join quiz room
- Quiz play / leaderboard / final results

#### 2. `backend`

REST API trung tâm xử lý:

- Authentication
- Quản lý quiz, question, answer, category
- Generate quiz bằng AI
- Upload và xử lý file
- Lưu kết quả chơi
- Export quiz

Một số endpoint nổi bật:

- `/api/auth/*`
- `/api/quizzes/*`
- `/api/questions/*`
- `/api/answer/*`
- `/api/final-result`
- `/api/files/*`

#### 3. `my-app`

Trang admin dùng Laravel + Filament:

- Quản lý quiz
- Quản lý category
- Quản lý người dùng
- Xem player results
- Theo dõi widget thống kê

---

## Cấu trúc thư mục

```text
QuizAI/
├── backend/   # Spring Boot API
├── client/    # React frontend
└── my-app/    # Laravel Filament admin
```

---

## Công nghệ sử dụng

### Frontend

- React 19
- TypeScript
- React Router
- Axios
- Firebase Realtime Database
- MUI
- Framer Motion
- React Three Fiber

### Backend

- Java 17
- Spring Boot 3
- Spring Security
- Spring Data JPA
- MySQL
- JWT
- Apache PDFBox
- Apache POI

### Admin

- PHP 8.2+
- Laravel 12
- Filament 3
- Vite
- Tailwind CSS 4

---

## Tính năng chính

### Người dùng cuối

- Đăng ký, đăng nhập và xác thực OTP
- Tạo quiz mới
- Sinh quiz bằng AI từ chủ đề nhập vào
- Tạo quiz từ file học liệu
- Tham gia phòng quiz qua link
- Chơi quiz và xem bảng xếp hạng
- Xem lại kết quả cuối cùng

### Quản trị viên

- Quản lý user
- Quản lý category
- Quản lý quiz và câu hỏi
- Theo dõi kết quả người chơi
- Xem dashboard thống kê

---

## Quick Start

### 1. Clone project

```bash
git clone <your-repo-url>
cd QuizAI
```

### 2. Chạy backend

Yêu cầu:

- Java 17+
- Maven
- MySQL

Tạo database, sau đó cấu hình file:

- `backend/src/main/resources/application.properties`

Chạy backend:

```bash
cd backend
mvn spring-boot:run
```

Backend mặc định chạy ở:

```text
http://localhost:8080
```

### 3. Chạy frontend

Yêu cầu:

- Node.js 18+ khuyến nghị
- npm

Cài dependencies và chạy:

```bash
cd client
npm install
npm start
```

Frontend mặc định chạy ở:

```text
http://localhost:3000
```

### 4. Chạy admin panel

Yêu cầu:

- PHP 8.2+
- Composer
- Node.js

Cài dependencies:

```bash
cd my-app
composer install
npm install
```

Tạo file môi trường:

```bash
cp .env.example .env
php artisan key:generate
php artisan migrate --seed
php artisan storage:link
```

Chạy admin:

```bash
php artisan serve
npm run dev
```

Admin mặc định chạy tại:

```text
http://127.0.0.1:8000/admin
```

Tài khoản seed mặc định trong project hiện tại:

- Email: `admin@example.com`
- Password: `12345678`

---

## Biến môi trường cần chuẩn bị

Tùy theo luồng bạn muốn dùng, project cần cấu hình các nhóm biến sau:

- **MySQL** cho backend và admin
- **JWT secret** cho backend
- **Firebase config** cho frontend
- **Mail/SMTP** cho OTP
- **OpenAI API key** cho AI quiz generation
- **Embedding service URL** nếu dùng luồng xử lý file có embedding

Gợi ý:

- Frontend đọc các biến `REACT_APP_*`
- Backend dùng `application.properties`
- Laravel admin dùng `.env`

---

## Luồng sử dụng tiêu biểu

### Tạo quiz bằng AI

1. Người dùng nhập chủ đề
2. Frontend gọi API generate quiz
3. Backend tạo câu hỏi bằng AI
4. Người dùng chỉnh sửa, lưu và chia sẻ quiz

### Tạo quiz từ tài liệu

1. Người dùng upload file học liệu
2. Backend trích nội dung file
3. AI sinh bộ câu hỏi từ nội dung đó
4. Quiz được lưu vào hệ thống để chơi hoặc quản lý sau này

### Chơi quiz

1. Người chơi vào link quiz
2. Join room
3. Chờ bắt đầu
4. Trả lời câu hỏi
5. Xem leaderboard và kết quả cuối

---

## Trạng thái hiện tại

Project đã có nền tảng khá đầy đủ cho một hệ thống quiz end-to-end:

- Frontend gameplay flow
- Backend REST API
- AI-powered generation
- File upload processing
- Admin dashboard

Nếu muốn đưa lên production, nên bổ sung thêm:

- Tách secrets khỏi source code
- Chuẩn hóa file `.env.example`
- Docker / docker-compose
- CI/CD
- Test coverage tốt hơn
- Tài liệu API chi tiết

---

## Hướng phát triển tiếp

- Ngân hàng câu hỏi dùng lại nhiều lần
- Phân quyền chi tiết hơn cho admin/editor
- Analytics cho quiz performance
- Public/private sharing tốt hơn
- Bộ đề theo môn học / cấp độ
- Social login hoặc SSO

---

## Ghi chú

README này được viết để làm landing page tổng cho toàn bộ monorepo. Nếu cần chi tiết hơn cho từng phần, có thể bổ sung thêm:

- `backend/README.md`
- `client/README.md`
- `my-app/README.md`

---

## License

Chưa khai báo license chính thức trong root project.

