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

## Lộ trình

Cập nhật ngày 31/12/2026. Chỉ sang giai đoạn sau khi có lý do đo được.

| # | Giai đoạn | Làm gì | Xong khi |
|---|---|---|---|
| 1 | Xử phạt xe máy, ô tô | Điều 7 (đã xong), Điều 6, phân biệt loại xe | Không lẫn mức phạt giữa hai loại xe |
| 2 | Đưa cho người dùng thử | Giao diện chat đơn giản, lưu câu hỏi, nút đúng/sai, xử lý khi Ollama tắt | Có câu hỏi thật từ người khác |
| 3 | Thêm quy tắc | Luật Trật tự, an toàn giao thông đường bộ (bản hợp nhất), các điều còn lại của Nghị định 168, tốc độ và khoảng cách | Trả lời được cả "có được phép không" lẫn "phạt bao nhiêu" |
| 4 | Agentic RAG | Tool tìm luật, đọc điều khoản; hội thoại nhiều lượt | Câu nhiều ý đúng hơn RAG thường |
| 5 | Biển báo và ảnh | 5a: nạp QCVN 41 dạng chữ. 5b: nhận ảnh | Nhận đúng biển, trích đúng quy định |
| 6 | Mở rộng | Luật Đường bộ 35/2024 (hạ tầng, vận tải) và văn bản hướng dẫn | |

### Giai đoạn 1

- Dữ liệu: Điều 6 và Điều 7 của Nghị định 168/2024, kèm phần sửa đổi của Nghị định 238/2026.
- Một câu hỏi, một câu trả lời, có trích dẫn Điều, Khoản, Điểm. Không tìm thấy thì nói không biết.
- Chỉ có API, luồng cố định: viết lại câu hỏi, tìm, trả lời, kiểm tra trích dẫn.

### Khi nào làm Agentic RAG

Cần đủ cả hai:

1. Có nhiều nguồn để chọn: cả quy tắc lẫn mức phạt (sau giai đoạn 3).
2. RAG thường sai rõ trên 10 đến 15 câu nhiều lỗi hoặc cần đọc hai văn bản.

### Khi nào nhận ảnh

Sau khi đã nạp dữ liệu biển báo dạng chữ. Model đọc ảnh thành mã và tên biển, rồi đi tiếp luồng tìm kiếm như câu hỏi thường. Ảnh có thể lộ biển số, mặt người: cần xử lý trước khi gửi ra ngoài.

### Nếu thời gian có hạn

Ưu tiên 1, 2, 4; giai đoạn 3 chỉ nạp một phần nhỏ Luật để đủ điều kiện cho giai đoạn 4.

### Chỉ làm khi đo thấy cần

- Xếp hạng lại bằng `bge-reranker-v2-m3`: khi đoạn đúng thường được tìm ra nhưng đứng thấp.
- Bảng từ lóng: chỉ vài từ đã đo thấy các cách khác vẫn sai.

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
| `law_question` | Các cách hỏi đời thường sinh sẵn cho từng đoạn, dùng để tìm |

- Migration: `V2__create_law_tables.sql`.
- Đoạn `BO_SUNG` (khoản tước bằng, trừ điểm) lưu trong MySQL, số liệu chép vào `law_penalty` của đoạn vi phạm, không đưa vào Elasticsearch.
- Văn bản sửa đổi: ghi `effective_to` cho dòng cũ, thêm dòng mới.
- `law_reference` (nối quy tắc với mức phạt) thêm ở giai đoạn sau.
