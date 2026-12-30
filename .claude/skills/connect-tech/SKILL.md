---
name: connect-tech
description: Nối công nghệ có sẵn trong project (cache, gửi và nhận event, tìm kiếm) vào nghiệp vụ thật. Dùng khi người dùng muốn "gửi event khi tạo", "xử lý khi có event", "cache lại", "tìm kiếm", "đồng bộ dữ liệu".
---

# Nối công nghệ vào nghiệp vụ

Project chỉ giữ những công nghệ được chọn lúc khởi tạo. Công nghệ không có mục riêng bên dưới nghĩa là **không có trong project**: hỏi người dùng trước khi thêm dependency mới.

Nguyên tắc chung:

- Service chỉ biết port ở `application/port/outbound`, không biết công nghệ phía sau.
- MySQL là nguồn dữ liệu chính. Những thứ khác có thể chậm hơn hoặc lệch, và phải làm lại được từ MySQL.
- Việc bên ngoài MySQL chỉ làm **sau khi commit**. Làm trong transaction thì rollback không hoàn tác được.
- Thêm tham số vào constructor của service thì sửa luôn test đang tạo service đó cho biên dịch được.

## Elasticsearch: tìm kiếm

`ProductSearchPort` và `ProductElasticsearchAdapter` là mẫu, chưa service nào gọi.

- **Tìm:** thêm method `search` vào use case, service gọi `productSearch.search(keyword, page)`, controller thêm endpoint. Mặc định chỉ lấy được 10.000 kết quả đầu.
- **Ghi:** gọi `index(product)` sau khi commit. Có consumer nhận event thì gọi ở đó, sau khi đọc lại sản phẩm từ repository. Không có thì đăng ký `TransactionSynchronization.afterCommit()` trong adapter, và bắt lỗi rồi ghi log, vì lúc này dữ liệu đã lưu xong.
- Dữ liệu vừa ghi mất khoảng 1 giây mới tìm thấy. Màn hình cần thấy ngay thì đọc từ MySQL.
- Đổi kiểu trường hoặc analyzer thì phải tạo index mới rồi ghi lại toàn bộ dữ liệu từ MySQL.

## Cache

Cache của `Product` đã hoạt động: adapter cache đứng trước repository, nên service không cần gọi gì.

Thêm cho nghiệp vụ khác thì làm theo `AbstractProductCacheAdapter` và class con của nó, giữ đủ các điểm sau:

- Chỉ cache đọc theo id. Danh sách và kết quả tìm kiếm thì không.
- Đang trong transaction ghi thì đọc thẳng DB.
- Xóa cache sau khi commit, ở mọi method ghi, kể cả xóa.
- Chỉ thêm cache khi dữ liệu đọc nhiều hơn ghi rõ rệt. Số dư, tồn kho thì không cache.

Caffeine: mỗi instance có cache riêng, nên chạy nhiều instance có thể đọc ra dữ liệu cũ cho tới khi hết `app.cache.ttl`.

## Sau khi nối

Biên dịch theo `AGENTS.md`. Báo người dùng cần bật container nào trong `docker-compose.yml` và đã đổi cấu hình gì.
