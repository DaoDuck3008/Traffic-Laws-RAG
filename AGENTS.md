# Quy tắc làm việc trong project

Backend Java 21, Spring Boot, MySQL, theo Hexagonal Architecture, một Maven module. `Product` là nghiệp vụ mẫu: khi không chắc viết thế nào, xem cách `Product` làm.

<!-- <tech:choice> -->

## Đây là template, chưa phải project thật

- Người dùng chạy `java Init.java` để chọn công nghệ và đổi tên package. **Không tự chạy lệnh này trong repo template**: nó xóa file thật. Muốn thử thì chạy trên bản sao.
- Code của công nghệ tùy chọn nằm trong package riêng, khai báo ở `PATHS` trong `Init.java`. Phần dùng chung được bọc trong cặp dòng đánh dấu `tech`.
- JPA và JDBC phải làm được cùng một việc: sửa một bên thì sửa cả bên kia.
- Mục "Kiểm tra" bên dưới chỉ áp dụng sau khi đã chạy Init. Sửa template thì phải chạy `./mvnw verify`.

<!-- </tech:choice> -->

## Kiến trúc

Phụ thuộc chỉ đi vào trong: `infrastructure → application → domain`.

| Package                           | Chứa                              | Không được dùng                                                           |
| --------------------------------- | --------------------------------- | ------------------------------------------------------------------------- |
| `domain`                          | model, exception, nghiệp vụ thuần | Spring, JPA, mọi thư viện ngoài                                           |
| `application`                     | port, service, command, event     | `infrastructure`, HTTP, JPA. Spring chỉ dùng `@Service`, `@Transactional` |
| `infrastructure/adapter/inbound`  | controller, dto, filter, consumer | `adapter/outbound`                                                        |
| `infrastructure/adapter/outbound` | DB, cache, client ra ngoài        | `adapter/inbound`                                                         |
| `infrastructure/config`           | cấu hình Spring                   |                                                                           |

- Controller chỉ gọi `XxxUseCase`, không gọi thẳng service hay repository.
- Exception và command đặt ở `domain` hoặc `application`, không đặt ở web adapter.
- `@Transactional` đặt ở service.

## Đặt tên

| Thành phần               | Tên                                                       | Package                                           |
| ------------------------ | --------------------------------------------------------- | ------------------------------------------------- |
| Port vào                 | `XxxUseCase`                                              | `application/port/inbound`                        |
| Dữ liệu vào của use case | `CreateXxxCommand`, `UpdateXxxCommand`                    | `application/port/inbound/command`                |
| Service                  | `XxxService`                                              | `application/service`                             |
| Port ra                  | `XxxPort`, với DB là `XxxRepositoryPort`                  | `application/port/outbound`                       |
| Adapter DB               | `XxxJpaRepositoryAdapter` hoặc `XxxJdbcRepositoryAdapter` | `adapter/outbound/mysql/jpa` hoặc `jdbc`          |
| Spring Data JPA          | `XxxJpaRepository`                                        | `adapter/outbound/mysql/jpa`                      |
| Entity JPA               | `XxxEntity`                                               | `adapter/outbound/mysql/jpa/entity`               |
| Mapper                   | `XxxMapper`                                               | cạnh nơi dùng                                     |
| Cache                    | `XxxRedisCacheAdapter`, `XxxCaffeineCacheAdapter`         | `adapter/outbound/cache`                          |
| Kafka                    | `XxxKafkaProducer`, `XxxKafkaConsumer`                    | `adapter/outbound/kafka`, `adapter/inbound/kafka` |
| Adapter khác             | `Xxx<CôngNghệ>Adapter`                                    | `adapter/outbound/<công nghệ>`                    |
| Controller               | `XxxController`                                           | `adapter/inbound/web/controller`                  |
| Request, response        | `CreateXxxRequest`, `XxxResponse`                         | `web/dto/request`, `web/dto/response`             |

- Tên file phải cho biết nó là gì và dùng công nghệ nào. **Không** dùng tiền tố `I` cho interface, không dùng hậu tố `Impl`.
- Method ở port DB: `findById`, `findAll`, `save`, `deleteById`.
- Method ở use case: `getById`, `getAll`, `create`, `update`, `delete`.

## Kiểm tra

- **Không viết test mới và không chạy bộ test**, trừ khi người dùng yêu cầu.
- Sửa code Java hoặc `pom.xml` xong thì biên dịch: `./mvnw -q test-compile` (Windows: `.\mvnw.cmd -q test-compile`).
- Đổi constructor hay method làm test có sẵn không biên dịch được thì sửa test đó cho khớp, không xóa.
- Khi báo cáo, nói rõ là mới biên dịch, chưa chạy thử.
- Báo thiếu file `.class` một cách khó hiểu thường là do IDE cùng ghi vào `target`: chạy lại với `clean`.

## Lỗi

- Nghiệp vụ ném `DomainException` hoặc class con, kèm `ErrorCode`. Mỗi nghiệp vụ có một enum `XxxErrorCode`.
- Service không biết mã HTTP. `ErrorType` được đổi sang HTTP ở `HttpStatusMapper`.
- Adapter đổi lỗi kỹ thuật (trùng khóa, sai version) thành exception của `application`.
- Không trả chi tiết nội bộ hay câu SQL cho client.

## Database

- Đổi bảng bằng file mới `V<số>__<mô_tả>.sql` trong `db/migration`. **Không sửa migration đã có.**
- Id là UUIDv7 (`UuidCreator.getTimeOrderedEpoch()`), cột `BINARY(16)`. Thời gian là `Instant`, cột `TIMESTAMP(6)`, giờ UTC.
- Bảng có thể bị sửa đồng thời thì có cột `version`.

## Cấu hình

- `application-local.yml` ghi đè `application.yml` và chứa đủ mọi cấu hình. Thêm hoặc đổi cấu hình thì sửa cả ba file: `application.yml`, `application-local.yml`, `application-local.yml.example`.
- Mật khẩu, secret chỉ nằm trong `application-local.yml`. Trong file `.example` chỉ để giá trị giả. Không in giá trị thật ra câu trả lời.

## Khác

- Comment viết tiếng Việt, ngắn, giải thích lý do chứ không nhắc lại code.
- Không log token, mật khẩu, dữ liệu cá nhân.
- Chỉ commit khi người dùng yêu cầu.
