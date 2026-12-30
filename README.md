# spring-hexagonal-starter

<p>
  <img alt="Java 21" src="https://img.shields.io/badge/Java-21-E76F00?logo=openjdk&logoColor=white">
  <img alt="Spring Boot 4.2" src="https://img.shields.io/badge/Spring_Boot-4.2-6DB33F?logo=springboot&logoColor=white">
  <img alt="MySQL 8.4" src="https://img.shields.io/badge/MySQL-8.4-4479A1?logo=mysql&logoColor=white">
  <!-- <tech:redis> -->
  <img alt="Redis 8" src="https://img.shields.io/badge/Redis-8-DC382D?logo=redis&logoColor=white">
  <!-- </tech:redis> -->
  <!-- <tech:kafka> -->
  <img alt="Kafka 4.4" src="https://img.shields.io/badge/Kafka-4.4-231F20?logo=apachekafka&logoColor=white">
  <!-- </tech:kafka> -->
  <!-- <tech:elasticsearch> -->
  <img alt="Elasticsearch 9.5" src="https://img.shields.io/badge/Elasticsearch-9.5-005571?logo=elasticsearch&logoColor=white">
  <!-- </tech:elasticsearch> -->
</p>

Backend Java theo **Hexagonal Architecture** (Ports & Adapters): nghiệp vụ nằm ở giữa, không phụ thuộc vào framework hay database.

<!-- <tech:choice> -->

## Giới thiệu

Đây là khung dự án dựng sẵn để bắt đầu một service Spring Boot + MySQL mà không phải làm lại phần lặp đi lặp lại: cấu trúc package, xác thực, xử lý lỗi, log, migration, Docker.

Clone về, chạy **một lệnh** để chọn công nghệ. Phần không chọn được xóa sạch cả code, cấu hình lẫn dependency, nên bạn nhận được một project gọn, chỉ có những gì mình cần.

- **Chạy được ngay:** có sẵn nghiệp vụ mẫu `Product` đi đủ các tầng, từ REST API tới MySQL.
- **Giữ đúng kiến trúc:** gọi sai tầng thì `ArchitectureTest` báo lỗi khi chạy test.
- **Sẵn cho AI agent:** quy tắc và skill nằm trong repo, agent viết code theo đúng cấu trúc này.

## Bắt đầu nhanh

Cần **Java 21**, **Docker** và **Git**.

**1. Lấy code về.** Bấm **Use this template** trên GitHub rồi clone repo mới của bạn.

**2. Chọn công nghệ:**

```bash
java Init.java
```

Hệ thống có sẵn Redis, Kafka, Elasticsearch, cho xem công nghệ nào dùng rồi mới thực hiện chạy dự án thật. Muốn chạy thẳng, không cần trả lời câu hỏi:

```bash
java Init.java --package=com.mycompany.order --name=order --db=jpa --cache=redis --keep=kafka --yes
```

| Tham số     | Giá trị                                 | Mặc định           |
| ----------- | --------------------------------------- | ------------------ |
| `--package` | tên package, ví dụ `com.mycompany.shop` | `com.example.demo` |
| `--name`    | tên project                             | phần cuối package  |
| `--db`      | `jpa`, `jdbc`                           | `jpa`              |
| `--cache`   | `caffeine`, `redis`, `none`             | `caffeine`         |
| `--keep`    | `kafka`, `elasticsearch`, cách nhau `,` | không giữ          |
| `--yes`     | bỏ qua câu hỏi, dùng mặc định           |                    |

**3. Chạy app** theo mục [Chạy app](#chạy-app) bên dưới.

> [!NOTE]
> Init chỉ chạy một lần rồi tự xóa chính nó. Nó dừng lại nếu còn thay đổi chưa commit, để bạn luôn hoàn tác được.
> Init không thêm lại được công nghệ đã xóa: cần lại thì copy từ repo template.

<!-- </tech:choice> -->

## Công nghệ có sẵn

<table>
  <tr>
    <th align="left">Công nghệ</th>
    <th align="left">Dùng để</th>
    <th align="left">Thư viện</th>
    <th align="left">Trạng thái</th>
    <th align="left">Cổng local</th>
  </tr>
  <tr>
    <td><b>MySQL</b></td>
    <td>Lưu dữ liệu chính, migration</td>
    <td>
      <!-- <tech:jpa> -->
      Spring Data JPA, MapStruct,
      <!-- </tech:jpa> -->
      <!-- <tech:jdbc> -->
      Spring JDBC (JdbcClient),
      <!-- </tech:jdbc> -->
      Flyway
    </td>
    <td>Đã nối</td>
    <td><code>3307</code></td>
  </tr>
  <!-- <tech:caffeine> -->
  <tr>
    <td><b>Caffeine</b></td>
    <td>Cache trong bộ nhớ của app</td>
    <td>Caffeine</td>
    <td>Đã nối</td>
    <td>không cần</td>
  </tr>
  <!-- </tech:caffeine> -->
  <!-- <tech:redis> -->
  <tr>
    <td><b>Redis</b></td>
    <td>Cache dùng chung giữa các instance</td>
    <td>Spring Data Redis</td>
    <td>Đã nối</td>
    <td><code>6380</code></td>
  </tr>
  <!-- </tech:redis> -->
  <!-- <tech:kafka> -->
  <tr>
    <td><b>Kafka</b></td>
    <td>Gửi và nhận event</td>
    <td>Spring Kafka</td>
    <td>Code mẫu, chưa nối</td>
    <td><code>9094</code></td>
  </tr>
  <!-- </tech:kafka> -->
  <!-- <tech:elasticsearch> -->
  <tr>
    <td><b>Elasticsearch</b></td>
    <td>Tìm kiếm không phân biệt dấu</td>
    <td>Elasticsearch Java Client</td>
    <td>Code mẫu, chưa nối</td>
    <td><code>9201</code></td>
  </tr>
  <!-- </tech:elasticsearch> -->
</table>

Phần nền luôn có:

| Nhóm       | Có sẵn                                                                                   |
| ---------- | ---------------------------------------------------------------------------------------- |
| API        | validation, phân trang, Swagger UI, lỗi trả về theo chuẩn `ProblemDetail`                |
| Bảo mật    | JWT (OAuth2 Resource Server), CORS chặn mặc định                                         |
| Theo dõi   | `X-Request-Id` trong mọi dòng log, log mỗi request, health check, metrics cho Prometheus |
| Chất lượng | JUnit, Testcontainers, ArchUnit, cấu hình format dùng chung                              |

## Chạy app

**1. Tạo cấu hình local**, nếu chưa có `application-local.yml`:

```bash
cp src/main/resources/application-local.yml.example src/main/resources/application-local.yml
```

**2. Bật database và các dịch vụ đi kèm:**

```bash
docker compose up -d --wait
```

<!-- <tech:choice> -->

Khi chưa chạy Init, lệnh trên bật tất cả và khá nặng máy. Chỉ cần thử nhanh thì bật riêng MySQL: `docker compose up -d --wait mysql`.

<!-- </tech:choice> -->

**3. Chạy app:**

```bash
./mvnw spring-boot:run
```

Trên PowerShell, dùng `.\mvnw.cmd spring-boot:run`.

| Địa chỉ                               | Nội dung       |
| ------------------------------------- | -------------- |
| http://localhost:8080/swagger-ui.html | tài liệu API   |
| http://localhost:8080/actuator/health | tình trạng app |

### Gọi thử API

Mọi API cần token. Script sau sinh token dùng được 1 giờ, chỉ dành cho máy local:

```bash
TOKEN=$(java scripts/DevToken.java)

curl -X POST http://localhost:8080/api/v1/products \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"sku":"KB-01","name":"Keyboard","price":25.5}'

curl http://localhost:8080/api/v1/products -H "Authorization: Bearer $TOKEN"
```

<details>
<summary>Bản cho PowerShell</summary>

```powershell
$headers = @{ Authorization = "Bearer $(java scripts/DevToken.java)" }
$body = '{"sku":"KB-01","name":"Keyboard","price":25.5}'

Invoke-RestMethod http://localhost:8080/api/v1/products -Method Post -Headers $headers -ContentType "application/json" -Body $body
Invoke-RestMethod http://localhost:8080/api/v1/products -Headers $headers
```

</details>

| Method | Đường dẫn                         | Việc                               |
| ------ | --------------------------------- | ---------------------------------- |
| `POST` | `/api/v1/products`                | tạo sản phẩm                       |
| `GET`  | `/api/v1/products/{id}`           | xem một sản phẩm                   |
| `GET`  | `/api/v1/products?page=0&size=20` | danh sách có phân trang            |
| `PUT`  | `/api/v1/products/{id}`           | sửa, gửi kèm `version` đã đọc được |

Lỗi luôn có dạng giống nhau, `code` là mã để client xử lý:

```json
{
  "status": 409,
  "title": "Conflict",
  "detail": "SKU KB-01 already exists",
  "code": "PRODUCT_SKU_EXISTS"
}
```

## Kiến trúc

```mermaid
flowchart LR
    client([Client]) --> web

    subgraph inbound ["adapter/inbound"]
        web[Controller]
    end
    subgraph core ["application + domain"]
        usecase{{UseCase}} --> service[Service] --> model[Model]
        service --> port{{Port}}
    end
    subgraph outbound ["adapter/outbound"]
        db[RepositoryAdapter]
    end

    web --> usecase
    port -.-> db --> mysql[(MySQL)]
```

```text
com.example.app
├── domain/                  model, exception: Java thuần
├── application/
│   ├── port/inbound/        UseCase và command
│   ├── port/outbound/       những gì service cần từ bên ngoài
│   └── service/             nghiệp vụ
└── infrastructure/
    ├── adapter/inbound/     nhận yêu cầu: controller, dto, filter
    ├── adapter/outbound/    gọi ra ngoài: MySQL và các công nghệ khác
    └── config/
```

Phụ thuộc chỉ đi vào trong: `infrastructure → application → domain`. Quy tắc đặt tên đầy đủ nằm trong [AGENTS.md](AGENTS.md#đặt-tên).

### Thêm một nghiệp vụ mới

Lấy `Product` làm mẫu, đi từ trong ra ngoài:

1. Model và `ErrorCode` trong `domain`.
2. `UseCase`, port ra và service trong `application`.
3. Migration mới trong `db/migration`, rồi adapter trong `adapter/outbound/mysql`.
4. Controller và DTO trong `adapter/inbound/web`.

## Dùng với AI agent

| File                                                   | Dùng để                                                           |
| ------------------------------------------------------ | ----------------------------------------------------------------- |
| [AGENTS.md](AGENTS.md)                                 | quy tắc kiến trúc, đặt tên, kiểm tra. `CLAUDE.md` tự nạp file này |
| [`add-feature`](.claude/skills/add-feature/SKILL.md)   | thêm nghiệp vụ mới đủ các tầng                                    |
| [`connect-tech`](.claude/skills/connect-tech/SKILL.md) | nối công nghệ có sẵn vào nghiệp vụ                                |

Trong Claude Code, cứ mô tả việc cần làm, ví dụ "thêm nghiệp vụ Order gồm mã đơn, khách hàng, tổng tiền", hoặc gọi thẳng `/add-feature`.

## Hướng dẫn từng công nghệ

<!-- <tech:choice> -->

### Đổi lựa chọn mà chưa chạy Init

Sửa trong `application-local.yml` rồi chạy lại app:

| Cấu hình               | Giá trị                                |
| ---------------------- | -------------------------------------- |
| `app.persistence.type` | `jpa` (mặc định), `jdbc`               |
| `app.cache.type`       | `caffeine` (mặc định), `redis`, `none` |

Khi chọn `jdbc` theo cách này, Hibernate vẫn khởi động. Chạy Init mới bỏ hẳn dependency JPA.

<!-- </tech:choice> -->

### MySQL

Đổi cấu trúc bảng bằng cách thêm file `V<số>__<mô_tả>.sql` trong `src/main/resources/db/migration`. App tự chạy file mới khi khởi động. Không sửa file đã chạy.

<!-- <tech:cache> -->

### Cache

Adapter cache đứng trước repository nên service không biết có cache. Chỉ cache khi đọc theo id, và cache bị xóa sau khi transaction ghi commit. Thời gian giữ đặt ở `app.cache.ttl`.

<!-- <tech:caffeine> -->

**Caffeine** nằm trong bộ nhớ của từng instance. Chạy nhiều instance thì instance khác có thể trả dữ liệu cũ cho tới khi hết `ttl`; khi đó nên dùng cache dùng chung.

<!-- </tech:caffeine> -->
<!-- <tech:redis> -->

**Redis** dùng chung cho mọi instance. Redis sập thì app ghi log cảnh báo và đọc từ MySQL.

<!-- </tech:redis> -->

<!-- </tech:cache> -->
<!-- <tech:kafka> -->

### Kafka

Producer và consumer là code mẫu, chưa service nào gọi. App chạy bình thường khi không có Kafka.

**Gửi event:** tiêm port vào service rồi gọi trong method có `@Transactional`:

```java
private final ProductEventPublisherPort eventPublisher;

Product saved = repository.save(product);
eventPublisher.publish(ProductEvent.created(saved));
```

**Nhận event:** đặt `app.kafka.consumer.enabled: true` rồi viết nghiệp vụ trong `ProductEventService`. Lỗi thì thử lại 2 lần, sau đó message vào topic `product-events-dlt`.

> [!WARNING]
> Event chỉ được gửi sau khi MySQL commit. Kafka hoặc app sập đúng lúc đó thì **event bị mất**, chỉ còn dòng log `Event lost`. Nghiệp vụ không được phép mất event thì cần thêm outbox.
> Ngược lại, một event cũng có thể đến nhiều lần, nên nghiệp vụ phải chạy lại được mà không sai.

<!-- </tech:kafka> -->
<!-- <tech:elasticsearch> -->

### Elasticsearch

`ProductSearchPort` là code mẫu, chưa service nào gọi. App chạy bình thường khi không có Elasticsearch.

- `index(product)`: gọi **sau khi** MySQL commit. Gọi trong transaction thì rollback vẫn để lại dữ liệu bên Elasticsearch.
- `search(keyword, page)`: tìm theo tên không phân biệt dấu, hoặc đúng SKU. Dữ liệu vừa ghi mất khoảng 1 giây mới tìm thấy.

> [!WARNING]
> Dữ liệu có thể lệch với MySQL nếu một lần `index` bị lỗi. Dùng thật thì nên có lệnh index lại toàn bộ từ MySQL.

<!-- </tech:elasticsearch> -->

## Cấu hình

| File                            | Chứa gì                                         | Commit    |
| ------------------------------- | ----------------------------------------------- | --------- |
| `application.yml`               | cấu hình chung, không có thông tin bảo mật      | có        |
| `application-local.yml`         | đầy đủ như trên, thêm mật khẩu DB và JWT secret | **không** |
| `application-local.yml.example` | file mẫu cho người mới clone                    | có        |

App tự dùng profile `local` khi không chỉ định profile nào. Giá trị trong `application-local.yml` **ghi đè** `application.yml`, nên khi sửa cấu hình chung nhớ sửa cả hai file.

## Phát triển

**Chạy test** (cần Docker đang bật):

```bash
./mvnw verify
```

**Format code:** VS Code tự format khi lưu. Java dùng extension Red Hat với `config/eclipse-formatter.xml`, YAML và Markdown dùng Prettier. IntelliJ dùng được file XML này qua plugin "Adapter for Eclipse Code Formatter".

**Build báo thiếu file `.class`** một cách khó hiểu thường là do IDE cùng ghi vào `target`. Chạy lại với `./mvnw clean verify`.

## Trước khi lên production

- [ ] Build jar từ CI. Jar build trên máy bạn có chứa `application-local.yml` cùng mật khẩu trong đó.
- [ ] Chạy với profile khác, ví dụ `prod`, và cấp mật khẩu DB, JWT secret từ bên ngoài.
- [ ] Có identity provider thì cấu hình `issuer-uri` và xóa bean `jwtDecoder` trong `SecurityConfig`.
- [ ] Tắt Swagger: `springdoc.api-docs.enabled=false` và `springdoc.swagger-ui.enabled=false`.
- [ ] Khai báo origin được phép gọi API ở `app.cors.allowed-origins`.
- [ ] `/actuator/prometheus` cần token. Mở cho Prometheus thì nên tách `management.server.port`.
