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

<!-- <tech:kafka> -->

## Kafka: gửi event

`ProductEventPublisherPort` và `ProductKafkaProducer` là mẫu, chưa service nào gọi.

1. Tiêm port vào service, gọi trong method có `@Transactional`, sau khi `save`:

   ```java
   Product saved = repository.save(product);
   eventPublisher.publish(ProductEvent.created(saved));
   return saved;
   ```

2. Nghiệp vụ khác thì tạo bộ riêng theo mẫu: `XxxEvent`, `XxxEventPublisherPort`, `XxxKafkaProducer`, và tên topic trong cấu hình.

Producer tự đợi commit rồi mới gửi. Kafka hoặc app sập đúng lúc đó thì **event bị mất**, chỉ còn log `Event lost`. Nghiệp vụ không được phép mất event (tiền, đơn hàng) thì báo người dùng, vì cần thêm outbox.

## Kafka: nhận event

1. Đặt `app.kafka.consumer.enabled: true`.
2. Viết nghiệp vụ trong `ProductEventService`. Consumer chỉ đọc message rồi gọi use case.
3. Topic mới thì khai báo thêm cả topic đó lẫn topic `-dlt` trong `KafkaConsumerConfig`.

- **Một event có thể đến nhiều lần.** Nghiệp vụ phải chạy lại được mà không sai. Gửi email, trừ tiền thì cần tự chống trùng bằng `eventId`.
- Lỗi thì cứ ném ra, đừng bắt rồi bỏ qua: retry và dead-letter topic đã có sẵn.

<!-- </tech:kafka> -->
<!-- <tech:elasticsearch> -->

## Elasticsearch: tìm kiếm

`ProductSearchPort` và `ProductElasticsearchAdapter` là mẫu, chưa service nào gọi.

- **Tìm:** thêm method `search` vào use case, service gọi `productSearch.search(keyword, page)`, controller thêm endpoint. Mặc định chỉ lấy được 10.000 kết quả đầu.
- **Ghi:** gọi `index(product)` sau khi commit. Có consumer nhận event thì gọi ở đó, sau khi đọc lại sản phẩm từ repository. Không có thì đăng ký `TransactionSynchronization.afterCommit()` trong adapter, và bắt lỗi rồi ghi log, vì lúc này dữ liệu đã lưu xong.
- Dữ liệu vừa ghi mất khoảng 1 giây mới tìm thấy. Màn hình cần thấy ngay thì đọc từ MySQL.
- Đổi kiểu trường hoặc analyzer thì phải tạo index mới rồi ghi lại toàn bộ dữ liệu từ MySQL.

<!-- </tech:elasticsearch> -->
<!-- <tech:cache> -->

## Cache

Cache của `Product` đã hoạt động: adapter cache đứng trước repository, nên service không cần gọi gì.

Thêm cho nghiệp vụ khác thì làm theo `AbstractProductCacheAdapter` và class con của nó, giữ đủ các điểm sau:

- Chỉ cache đọc theo id. Danh sách và kết quả tìm kiếm thì không.
- Đang trong transaction ghi thì đọc thẳng DB.
- Xóa cache sau khi commit, ở mọi method ghi, kể cả xóa.
- Chỉ thêm cache khi dữ liệu đọc nhiều hơn ghi rõ rệt. Số dư, tồn kho thì không cache.

<!-- <tech:redis> -->

Redis: đổi cấu trúc model thì tăng số trong tiền tố khóa (`product:v1:` thành `product:v2:`). Redis lỗi chỉ ghi log rồi đọc từ DB, không làm hỏng request.

<!-- </tech:redis> -->
<!-- <tech:caffeine> -->

Caffeine: mỗi instance có cache riêng, nên chạy nhiều instance có thể đọc ra dữ liệu cũ cho tới khi hết `app.cache.ttl`.

<!-- </tech:caffeine> -->

<!-- </tech:cache> -->

## Sau khi nối

Biên dịch theo `AGENTS.md`. Báo người dùng cần bật container nào trong `docker-compose.yml` và đã đổi cấu hình gì.
