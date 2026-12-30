---
name: add-feature
description: Thêm một nghiệp vụ hoặc bảng mới (ví dụ Order, Customer) hay thêm chức năng, endpoint cho nghiệp vụ có sẵn, đi đủ các tầng từ domain tới REST API. Dùng khi người dùng nói "thêm nghiệp vụ", "thêm API", "tạo CRUD", "thêm bảng".
---

# Thêm nghiệp vụ mới

Tên và vị trí file theo `AGENTS.md`. Dưới đây `Xxx` là tên nghiệp vụ, `Product` là mẫu để đọc và làm theo.

## Trước khi viết

1. Xác định: các trường và ràng buộc, trường nào là duy nhất, thao tác nào cần có, có bị sửa đồng thời không. Thiếu thông tin làm thay đổi cấu trúc bảng thì hỏi, còn lại chọn cách hợp lý và nói rõ đã chọn gì.
2. Đọc các file `Product` tương ứng.
3. Chỉ làm thao tác được yêu cầu. Không tự thêm xóa, tìm kiếm, cache hay event.

## Thứ tự: từ trong ra ngoài

1. **`domain`**
   - `model/Xxx.java`: record, tự kiểm tra ràng buộc trong constructor, có method thể hiện nghiệp vụ (`create`, `change`).
   - `exception/XxxErrorCode.java`: enum hiện thực `ErrorCode`.
2. **`application`**
   - `port/inbound/XxxUseCase.java` và các command trong `port/inbound/command`.
   - `port/outbound/XxxRepositoryPort.java`: chỉ khai báo method thật sự dùng.
   - `service/XxxService.java`: `@Transactional`, với thao tác đọc thì `readOnly = true`.
   - Phân trang dùng `PageQuery` và `PageResult`, không dùng `Page` của Spring Data.
3. **Migration** `V<số tiếp theo>__create_xxx.sql`. Đặt tên cho ràng buộc duy nhất (`uk_xxx_yyy`), và thêm index cho cột dùng để lọc.
4. **`adapter/outbound/mysql`**: xem mục bên dưới.
5. **`adapter/inbound/web`**
   - `dto/request`: kiểm tra định dạng bằng annotation validation. Độ dài tối đa phải khớp với cột trong bảng.
   - `dto/response/XxxResponse.java` có method `from(Xxx)`. Không trả thẳng model hay entity.
   - `controller/XxxController.java`: chỉ chuyển dữ liệu và gọi use case. Tạo mới trả 201 kèm `Location`.
6. Biên dịch theo mục "Kiểm tra" trong `AGENTS.md`.

`GlobalExceptionHandler` tự xử lý `ErrorCode` mới, không cần sửa. API mới mặc định yêu cầu đăng nhập; cần công khai hay phân quyền riêng thì hỏi người dùng rồi sửa `SecurityConfig` hoặc dùng `@PreAuthorize`.

<!-- <tech:jpa> -->

## Lưu dữ liệu bằng JPA

- Trong `mysql/jpa`: `entity/XxxEntity`, `XxxJpaRepository`, `XxxMapper` (MapStruct), `XxxJpaRepositoryAdapter`.
- Entity không có logic và không ra khỏi adapter.
- Dùng `saveAndFlush` để lỗi ràng buộc xuất hiện ngay trong adapter, rồi đổi thành `ResourceConflictException`.
- Quan hệ giữa các bảng: ưu tiên lưu id. Cần `@ManyToOne` thì để `LAZY` và tránh truy vấn N+1.

<!-- </tech:jpa> -->
<!-- <tech:jdbc> -->

## Lưu dữ liệu bằng JDBC

- Một class `XxxJdbcRepositoryAdapter` trong `mysql/jdbc`, dùng `JdbcClient`.
- Luôn truyền giá trị bằng tham số `:ten`, không nối chuỗi vào SQL.
- Làm theo `ProductJdbcRepositoryAdapter` khi đổi UUID sang `byte[]`, ghi thời gian theo UTC và kiểm tra `version` trong câu `UPDATE`.

<!-- </tech:jdbc> -->
<!-- <tech:choice> -->

## Khi còn là template

Viết cả bản JPA lẫn JDBC, mỗi bản có `@ConditionalOnProperty` như `Product`.

<!-- </tech:choice> -->

## Khi báo cáo

Liệt kê endpoint mới, file migration, và những điều đã tự quyết định để người dùng kiểm tra lại.
