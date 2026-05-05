# Hướng dẫn chạy Ứng dụng Desktop (Java Swing)

Dự án Java Swing đã được tổ chức lại theo cấu trúc phân hệ tương tự bản Web.

## 1. Cấu trúc thư mục (`swing_app/`)
- `client/`: Giao diện dành cho người dùng (Auth, Chat, Modals).
- `admin/`: Giao diện dành cho quản trị viên (Dashboard, Management, Additional).

## 2. Cách chạy ứng dụng
Vì các file đã được đặt trong các `package`, bạn cần chạy chúng từ thư mục gốc `swing_app`.

**Lệnh chạy ví dụ (từ thư mục `swing_app`):**
```bash
# Chạy màn hình Chat chính của Client
java -cp ".;../flatlaf.jar" client.workspace.ChatDashboardView

# Chạy màn hình Admin Dashboard
java -cp ".;../flatlaf.jar" admin.dashboard.AdminDashboardView
```

**Lưu ý:** Đảm bảo file `flatlaf.jar` nằm ở thư mục gốc `d:\chat_bao_mat`.

## 3. Danh sách các View chính:
- `client.auth.LoginView`
- `client.workspace.ChatDashboardView`
- `admin.dashboard.AdminDashboardView`
- `admin.management.UserManagementView`
- ... và các view khác theo chức năng.

