# Pepper Test · giai đoạn 1

Android 10 trở lên. Chưa có vòng farm. Không đọc nội dung cửa sổ, không cần quyền vẽ trên ứng dụng khác.

## Build bằng GitHub Actions
Đưa nội dung thư mục PepperTest vào gốc repo, gồm cả .github/workflows/apk.yml. Sau push, mở Actions → Pepper APK → lần chạy thành công → Artifacts → PepperTest-debug. Giải nén rồi cài app-debug.apk trên UGPhone. Workflow dùng Gradle 8.9, JDK 17 và SDK 35, không cần wrapper.

## Thử trên UGPhone
1. Mở Pepper Test → Mở Trợ năng → Ứng dụng đã cài đặt hoặc Dịch vụ đã tải xuống → Pepper Test → bật và xác nhận. Nếu máy chặn dịch vụ, kiểm tra chính sách của bản UGPhone đang dùng.
2. Vào Roblox, giữ màn hình ngang, ưu tiên joystick cố định. Kéo dòng trên cùng của bảng nổi tránh vùng điều khiển. Bảng có hiệu lực cả ngoài game.
3. Bấm Chọn Joystick rồi chạm tâm joystick. Lặp lại với Chọn Đánh và Chọn Ô 1. Mỗi lần lớp phủ chỉ lấy một điểm. Chọn lại nếu đổi HUD. Tọa độ lưu riêng theo kích thước màn hình.
4. A kéo thẳng lên 12% chiều cao màn hình trong 250 ms rồi giữ đến hết 2 giây. B làm tương tự trong 5 giây và giữ đồng thời nút đánh từ đầu đến cuối. C chạm ô 1 trong 90 ms, có thể dùng vật phẩm thật.
5. Không chạm màn hình trong lúc chạy. Thời lượng danh định có thể tăng nhẹ do thời gian nối đoạn. Xong chỉ xác nhận Android hoàn tất cử chỉ. Kiểm tra nhân vật có di chuyển và đánh cùng lúc, có nhả sau khi xong và ô 1 có kích hoạt đúng một lần. Ghi lại trạng thái nếu bị hủy.
6. Tắt Pepper Test trong Trợ năng khi thử xong. Bản này chưa có Pause/Stop.