# Pepper Test 2.0 · Android 10+

[Tải APK debug](https://github.com/namecupdosao-dotcom/pepper-test/releases/download/latest/app-debug.apk). Nếu Android báo chữ ký khác, ghi lại tọa độ trước khi gỡ bản cũ vì gỡ sẽ xóa cài đặt.

1. Bật Trợ năng → Pepper Test. Trong Roblox, đứng ở Pepper Patch, khóa hướng camera và dùng joystick cố định. Bảng hoạt động trên mọi ứng dụng, hãy Stop trước khi đổi ứng dụng.
2. Kéo dòng trạng thái ra khỏi các nút game. Chọn Căn rồi chạm từng mục và chạm vị trí tương ứng trong game. Có thể chọn từ app nếu Roblox đang ở ngay phía sau. Tọa độ lưu theo độ phân giải. Ô 1 phải chứa Supreme Saturator.
3. Thử A (2 giây), B (5 giây kèm đánh), C (dùng ô 1). Số ms hiển thị tính đến callback, có thể trễ hơn sự kiện nhả.
4. Start ép góc trên trái 3000 ms, đi phải 1050 ms, xuống 800 ms, chạm ô 1 rồi đánh khi chạy chữ X và rắn 5 hàng. Sau 3 vòng app căn lại góc. Đổi góc sẽ đảo hướng bù tương ứng. Các số này là điểm khởi đầu, cần chỉnh theo camera và tốc độ. Chỉnh speedScale khoảng 29 / tốc độ thực, không tự đọc buff. Đường đi cân bằng theo thời gian, va chạm hoặc thay đổi tốc độ có thể làm lệch vị trí.
5. Pause rồi Start sẽ căn lại góc và tiếp tục thời gian chờ còn lại. Stop xóa phiên. Khi nhận lệnh dừng, app hủy chuỗi bằng một chạm ngắn vào thanh kéo. Android và mạng cloud có thể gây trễ. Nếu cử chỉ bị ngắt, kiểm tra trạng thái rồi Start lại.
6. Ô 2, ô 3 và nhảy mặc định tắt. Căn trước khi bật và lưu. Đếm từ Start, dùng giây thực, mỗi lần chỉ ghép một chạm phụ. Khi thay đổi cấu hình hãy Stop rồi Start. Không tự kiểm tra túi hoặc số vật phẩm.

GitHub Actions dùng JDK 17, Gradle 8.9, SDK 35. Mỗi push thành công thay APK tại tag latest.