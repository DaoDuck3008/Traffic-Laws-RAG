# Phạm vi project: hỏi đáp luật giao thông đường bộ Việt Nam

Chốt ngày 30/12/2026. Mục tiêu chính: **học RAG** và Elasticsearch qua một bài toán thật.

Đích cuối là luật giao thông đường bộ nói chung (mọi đối tượng tham gia giao thông). Giai đoạn 1 chỉ làm xe máy và ô tô.

## Công nghệ

| Phần | Chọn |
|---|---|
| Ứng dụng | Java 21, Spring Boot 4.2, Hexagonal Architecture |
| Dữ liệu gốc | MySQL: văn bản, chunk, metadata, hiệu lực, lịch sử hỏi đáp |
| Tìm kiếm | Elasticsearch: vector và từ khóa (BM25), lọc theo đối tượng áp dụng |
| Embedding | `bge-m3` chạy bằng Ollama (dense, 1024 chiều) |
| LLM | `deepseek-flash`; `deepseek-v4-pro` để so sánh |
| Gọi model | Tự viết bằng `RestClient`, chưa dùng Spring AI |

MySQL là nguồn dữ liệu gốc. Index Elasticsearch phải dựng lại được từ MySQL.

## Giai đoạn 1: bản đầu

- Dữ liệu: Nghị định 168/2024, **chỉ Điều 6 (ô tô) và Điều 7 (xe máy)**, kèm phần sửa đổi của Nghị định 238/2026.
- Câu hỏi: mức phạt và trừ điểm giấy phép lái xe.
- Một câu hỏi, một câu trả lời, có trích dẫn Điều, Khoản, Điểm. Không tìm thấy thì nói không biết.
- Chỉ có API, chưa làm giao diện.
- Chưa dùng tool calling.

Các bước:

1. Dựng project từ template (JPA, Elasticsearch; không cache, Kafka).
2. Chia đoạn theo Điều, Khoản, Điểm; lưu MySQL. Mỗi chunk tự đọc hiểu được, có trường đối tượng áp dụng (một chunk có thể có nhiều đối tượng).
3. Soạn khoảng 30 câu hỏi mẫu kèm đáp án.
4. Tạo embedding, đánh index, tìm bằng vector. Đo: đoạn đúng có nằm trong top 5 không.
5. Thêm tìm từ khóa, gộp hai kết quả bằng RRF trong Java, đo lại.
6. Ghép DeepSeek sinh câu trả lời.

Xong khi: chạy được bộ câu hỏi mẫu và biết tỉ lệ tìm đúng, trả lời đúng.

## Giai đoạn sau

| Thứ tự | Nội dung |
|---|---|
| 2 | Các điều còn lại của Nghị định 168 (xe đạp, người đi bộ, xe máy chuyên dùng, chủ xe...); Luật Trật tự, an toàn giao thông đường bộ (bản hợp nhất) |
| 3 | Tốc độ, khoảng cách an toàn |
| 4 | Biển báo (QCVN 41), gồm xử lý hình ảnh |
| 5 | Xếp hạng lại bằng `bge-reranker-v2-m3` |
| 6 | Hội thoại nhiều lượt; tool calling (nhiều hành vi, dẫn chiếu, cộng mức phạt) |
| 7 | Giao diện |
| 8 | Luật Đường bộ 35/2024 (hạ tầng, vận tải) và văn bản hướng dẫn |

Spring AI: tùy chọn, viết lại một phần để so sánh sau khi đã hiểu cách tự làm.

## Cần kiểm tra trước khi nạp

- Lấy văn bản gốc từ Công báo hoặc cổng chính phủ, không lấy từ bài tóm tắt.
- Thông tư 38/2024/TT-BGTVT (tốc độ) và QCVN 41:2024 (biển báo): **chưa xác minh còn hiệu lực**.
- Chính phủ đang chỉ đạo sửa tiếp Nghị định 168: kiểm tra lại văn bản mới trước mỗi đợt nạp.

## Không làm

Kafka, Redis, microservice, fine-tune model.

## Thiết kế dữ liệu

Chốt: **Elasticsearch làm vector database** (`dense_vector`, kNN) kiêm tìm từ khóa. MySQL giữ bản gốc, không lưu vector.

| Bảng MySQL | Chứa |
|---|---|
| `law_document` | Mỗi văn bản một dòng |
| `law_chunk` | Mỗi điểm một dòng (khoản không có điểm thì cả khoản), dùng chung cho mọi loại nội dung |
| `law_penalty` | Mức phạt, trừ điểm, tước bằng; chỉ đoạn xử phạt mới có |

- Migration: `V2__create_law_tables.sql`.
- Đoạn `BO_SUNG` (khoản tước bằng, trừ điểm) lưu trong MySQL, số liệu chép vào `law_penalty` của đoạn vi phạm, không đưa vào Elasticsearch.
- Văn bản sửa đổi: ghi `effective_to` cho dòng cũ, thêm dòng mới.
- `law_reference` (nối quy tắc với mức phạt) thêm ở giai đoạn sau.
