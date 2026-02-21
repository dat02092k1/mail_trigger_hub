# MailGram - Gmail Push Notification Processor

Dự án này triển khai hệ thống nhận thông báo Gmail mới thông qua Google Cloud Pub/Sub và xử lý bằng Spring Boot.

## Luồng hoạt động (Workflow)
1. **Gmail** nhận mail mới.
2. **Gmail API (Watch)** gửi thông báo đến **GCP Pub/Sub Topic**.
3. **Pub/Sub Subscription (Push)** gửi webhook POST yêu cầu đến **Spring Boot App**.
4. **Spring Boot App** nhận webhook -> Fetch mail nội dung -> Filter sender -> Xử lý (Logic nghiệp vụ).

## Yêu cầu hệ thống
- Java 17+
- Maven
- Một Project trên Google Cloud Console.

## Hướng dẫn cài đặt Google Cloud

### 1. Tạo Google Cloud Project
- Truy cập [GCP Console](https://console.cloud.google.com/).
- Bật **Gmail API**.

### 2. Tạo Pub/Sub Topic & Subscription
- Tạo một Topic tên là `gmail-notifications`.
- Cấp quyền `Publisher` cho Gmail Service Account: `gmail-api-push@system.gserviceaccount.com` trên Topic này.
- Tạo một **Subscription** (loại **Push**).
- Endpoint URL của Subscription sẽ là: `https://your-domain.com/api/webhook/gmail` (Bạn cần dùng ngrok hoặc deploy lên server có https công khai).

### 3. Cấu hình Gmail Watch
Bạn cần gọi API `watch()` của Gmail để đăng ký nhận thông báo. Bạn có thể dùng `curl` hoặc viết một script nhỏ:
```bash
POST https://gmail.googleapis.com/gmail/v1/users/me/watch
Content-Type: application/json
Authorization: Bearer [YOUR_ACCESS_TOKEN]

{
  "topicName": "projects/[PROJECT_ID]/topics/gmail-notifications",
  "labelIds": ["INBOX"]
}
```
*Lưu ý: Đăng ký này hết hạn sau 7 ngày, nên trong thực tế bạn cần một Scheduler để gọi lại `watch()` định kỳ.*

### 4. Service Account Credentials
- Tạo Service Account trong GCP.
- Tải file JSON credentials.
- Phân quyền Domain-wide Delegation (nếu dùng Workspace) hoặc cấp quyền truy cập email cần thiết.
- Cập nhật đường dẫn file JSON vào `application.yml`.

## Cấu hình Ứng dụng
Chỉnh sửa file `src/main/resources/application.yml`:
- `google.credentials.path`: Đường dẫn tới file credentials JSON.
- `google.gmail.user-email`: Email cần theo dõi.
- `app.filter.sender`: Tên hoặc email sender cần filter (để trống nếu muốn nhận tất cả).

## Chạy ứng dụng
```bash
mvn spring-boot:run
```

## Production Notes
1. **Security**: Nên thêm một token bí mật vào URL webhook (ví dụ: `?token=xxx`) và kiểm tra trong Controller để đảm bảo request thực sự đến từ Google.
2. **Renewal**: `watch()` cần được gia hạn mỗi 7 ngày.
3. **History ID**: Code hiện tại fetch message mới nhất để đơn giản hóa. Để tối ưu hơn, nên dùng `historyId` để duyệt qua danh sách các thay đổi cụ thể.
