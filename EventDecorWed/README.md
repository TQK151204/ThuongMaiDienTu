# EventDecor– Web thương mại điện tử tổ chức sự kiện & tiệc cưới (Spring Boot + Thymeleaf)

## Chạy
JDK 17+, Maven 3.9+ (mặc định dùng H2, không cần cài DB):

    mvn spring-boot:run

Mở http://localhost:8080

Tài khoản mẫu:
- Admin: `admin@shop.com` / `admin123`
- Nhà cung cấp: `provider@shop.com` / `provider123` (đã có 4 dịch vụ mẫu)
- Khách hàng: tự đăng ký tại /register

## Điểm riêng của miền sự kiện
- Mỗi dịch vụ có loại sự kiện (cưới, ăn hỏi, sinh nhật, doanh nghiệp...), danh mục, phong cách, thành phố, sức chứa.
- Giá tính theo: trọn gói / theo khách / theo bàn 10 khách.
- Không có "tồn kho" mà có **lịch trống theo ngày**: mỗi dịch vụ nhận tối đa N lượt/ngày; ngày kín lịch được hiển thị và bị chặn đặt. Hủy đơn thì ngày được trả lại.
- Đặt cọc 30%, phần còn lại thanh toán sau khi nhà cung cấp xác nhận (online là giả lập – thay `OrderService.pay()` bằng VNPay/MoMo).
- Khách ghi chú chủ đề/tông màu; nhà cung cấp xem lịch sự kiện sắp tới theo ngày.

## Cấu hình thêm
Đổi MySQL / bật Google Login / bật gửi mail quên mật khẩu: xem `src/main/resources/application.properties`
(Google redirect URI: http://localhost:8080/login/oauth2/code/google, biến môi trường GOOGLE_CLIENT_ID / GOOGLE_CLIENT_SECRET).
