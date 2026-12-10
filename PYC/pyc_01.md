Nâng cấp nghiệp vụ:
1.
- admin hiện tại phải tạo thủ công các chuyến đi mỗi ngày -> tạo mới lại 1 số tuyến xe cố định vào 1 khung giờ hoặc khi chạy app đối với local. Khách hàng có thể đặt trc chuyến đi nên sẽ tạo trước 1-2 tháng cho các chuyến đi cố định.

2.
- ở giao diện của khách hàng sẽ có thêm phần thông báo đến từ admin mỗi khi admin thông báo cập nhật
- admin sẽ thêm phần gửi thông báo đến tài khoản của tài xế và khách hàng.
hoặc chatbot AI sẽ thông báo điều đó (triển khai chatbot sau)

3.
- Thêm chức năng quên mật khẩu
- Thêm tính năng thông báo
- Cải thiện chức năng Điểm đánh giá 
- cải thiện Danh sách admin bị cắt cứng

4.
Tôi đang tính sử dụng ZaloPay sandbox để xử lý phần thanh toán (xử lý sau).
- Phần xử lý refund tôi muốn chia ra 2 trường hợp:
 + Nếu là khách hàng tự hủy chuyến thì sẽ cộng thẳng vào tài khoản trên hệ thống
 + Nếu trường hợp pending đặc biệt thì sẽ cho vào phần khiếu nại gửi lý do và ảnh. Sau đó admin sẽ xem và duyệt.

5. 
Khách hàng nhận bàn giao chưa có cách triển khai: không có cấu hình production, hướng dẫn deploy, backup định kỳ, log hay giám sát.( chưa cần dùng đến vì chưa phải sản phẩm đem ra bán, chỉ demo cách cài và sử dụng thôi)

6.
các auto testcase để sau

7.
- Giới hạn các lần nhập sai 5 lần. Khi vượt quá sẽ bị khóa và sẽ được yêu cầu admin mở lại.
- thêm đăng nhập bằng tài khoản google (để sau)
- Thêm thời gian chờ (Rate Limiting) giữa các lần gửi OTP để tránh spam.
- Không chỉ giới hạn ở frontend vì kẻ tấn công có thể gọi API trực tiếp. Kiểm tra và giới hạn tại backend.
- Lưu số lần thử trong database để tránh mất trạng thái khi server khởi động lại.
- Không khóa tài khoản vĩnh viễn chỉ vì nhập sai nhiều lần, tránh bị lợi dụng để gây từ chối dịch vụ (DoS).
- Tiêu chí kiểm tra sau khi sửa:
  + Nhập sai quá 5 lần phải bị từ chối.
  + Không thể vượt giới hạn bằng cách gọi API trực tiếp.
  + Hết thời gian khóa có thể thử lại bình thường.

L-09 / L-12: OTP lưu nguyên văn và trả thẳng trong response
-Vấn đề:
Có hai rủi ro độc lập:
OTP được lưu nguyên văn trong database. Nếu database bị lộ, kẻ tấn công có thể sử dụng OTP chưa hết hạn.
API trả OTP trực tiếp trong response. Người dùng hoặc kẻ tấn công có thể lấy mã từ Network, DevTools hoặc các công cụ kiểm tra API.
-Giải pháp đề xuất:
 Không lưu OTP dạng plaintext
Thay vì lưu OTP trực tiếp, hãy lưu giá trị hash của OTP.
Không trả OTP trong API response
-Tiêu chí kiểm tra sau khi sửa:
Database không chứa OTP nguyên văn.
Response API không chứa OTP.
OTP hết hạn không thể sử dụng.
OTP đã sử dụng không thể xác thực lần thứ hai.
L-10: Token đăng nhập lưu trong sessionStorage
Không còn token trong localStorage hoặc sessionStorage.
Tiêu chí sau khi sửa: 
để backend thiết lập cookie với các thuộc tính bảo mật,Thay đổi trong frontend:Thay vì tự lấy token và gắn vào header thì sử dụng phương thức nào đó
Cookie có HttpOnly, Secure, SameSite.
API vẫn xác thực được người dùng.
Đăng xuất phải vô hiệu hóa phiên đăng nhập.
L-05: Gửi mã vé đến api.qrserver.com để tạo QR Code
thay vì gửi mã đến bên t3 thì dùng javascript hoặc node.js hoặc ngôn ngữ nào đó có sẵn trong dự án, sử dụng thư viện qr code 

8.
-Lưu ảnh trong DB thành đường dẫn đến ảnh
-chia nhỏ code ở các file ra thành các phần dùng chung để các dòng code dễ bảo trì
-thanh toán online sẽ xử lý sau.

9.
-lên vip đổi thành >=100 vé đã mua
-Nếu dự án đã sử dụng Pinia hoặc Vuex, nên tận dụng Store hiện có thay vì tạo thêm cơ chế quản lý trạng thái mới. Đề xuất tạo Store riêng cho quy trình đặt vé
-chỉnh lại các file tài liệu cũ so với yêu cầu thay đổi mới.