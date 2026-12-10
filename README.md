# Âm Lịch Widget Trong Suốt (Android)

Dự án Android hoàn chỉnh chứa thuật toán **Âm lịch Hồ Ngọc Đức** (chạy offline 100%, chuẩn múi giờ Việt Nam UTC+7, tự tính Can Chi và tháng nhuận) cùng Widget màn hình chính hỗ trợ 3 mức độ trong suốt:
- **Trong suốt 100%** (chữ trắng đổ bóng sắc nét)
- **Kính mờ tối 25%** (dễ đọc trên hình nền sáng)
- **Kính mờ tối 50%** (tương phản cao)

---

## Cách 1: Xuất file `.apk` tự động trên Cloud (Không cần cài Android Studio)
1. Giải nén file `.zip` này.
2. Tạo một Repository mới (Public hoặc Private) trên **GitHub.com** và tải toàn bộ thư mục bên trong lên.
3. Chuyển sang tab **Actions** trên GitHub -> chọn **Build Android APK** -> nhấn **Run workflow**.
4. Đợi khoảng 2 phút, tải tệp **`AmLichWidget-debug-apk`** về và cài đặt thẳng lên điện thoại Android.

---

## Cách 2: Biên dịch `.apk` trực tiếp trên máy tính bằng Android Studio
1. Giải nén file `.zip` này.
2. Mở **Android Studio** -> **Open** -> chọn thư mục `AmLichWidget`.
3. Đợi Gradle đồng bộ xong -> trên thanh menu chọn **Build** -> **Build Bundle(s) / APK(s)** -> **Build APK(s)**.
4. Lấy file `app-debug.apk` tại `app/build/outputs/apk/debug/app-debug.apk` và cài lên điện thoại.
