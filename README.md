# Âm Lịch Widget Trong Suốt v4.0 (Android)

## Nâng cấp trong phiên bản v4.0
1. **Ẩn hoàn toàn tên App dưới Widget trên điện thoại Vivo (Funtouch OS / OriginOS):** Sử dụng nhãn không độ rộng (`&#8203;`) cho `<application>` và `<receiver>` trong khi giữ nguyên tên hiển thị cho biểu tượng ứng dụng chính.
2. **Cài đè trực tiếp không cần xóa bản cũ:** Tích hợp chứng chỉ ký số cố định (`app/amlich-signing.jks`) cho mọi bản build nên các phiên bản sau luôn cùng chữ ký và cài đè mượt mà.
3. **Cập nhật Online ngay trong ứng dụng:** Tự động kiểm tra bản phát hành mới nhất từ GitHub Releases (`duytu1207/AmLichWidget`), tải gói `.apk` trực tiếp và mở trình cài đặt cập nhật đè ngay trong app.
