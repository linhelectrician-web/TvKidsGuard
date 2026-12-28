# TV Kids Guard (Google TV / Android TV)

Mã nguồn hoàn chỉnh bao gồm:
- Đếm ngược thời gian xem TV chạy ngầm (`TvGuardService.kt`)
- Nhắc nhở khi còn 5 phút (giữ màn hình đến khi bấm **"Dạ con biết rồi"**)
- Khóa toàn màn hình khi hết giờ, mở bằng mã PIN (mặc định `1234`)
- Game Toán lớp 1 theo chuỗi câu đúng liên tiếp (`MathGameEngine.kt`)
- Cấu hình số lượt thưởng/ngày & số câu đúng liên tiếp (`MainActivity.kt`)
- GitHub Actions workflow (`.github/workflows/build-apk.yml`) để tự động build APK

## Lưu ý khi build trên GitHub Actions
Thư mục này chưa kèm `gradlew`, `gradlew.bat` và `gradle/wrapper/gradle-wrapper.jar` (file nhị phân). Bạn chỉ cần chép 3 file đó từ một dự án Android Studio / Gradle 8.7 trống vào đúng vị trí trước khi đẩy lên GitHub.
