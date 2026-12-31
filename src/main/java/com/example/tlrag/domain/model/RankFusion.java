package com.example.tlrag.domain.model;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

/**
 * Reciprocal Rank Fusion: gộp nhiều danh sách theo thứ hạng, không theo điểm, vì điểm
 * cosine và điểm BM25 không cùng thang đo.
 */
public final class RankFusion {

    // hằng số quen dùng: làm mềm khoảng cách giữa hạng 1 và các hạng sau
    private static final int K = 60;

    private RankFusion() {
    }

    /**
     * Mỗi danh sách cho một đoạn 1 / (60 + hạng) điểm, rồi cộng lại. Ví dụ:
     *   A hạng 1 ở vector, không có ở từ khóa: 1/61        = 0,0164
     *   B hạng 3 ở vector, hạng 4 ở từ khóa:   1/63 + 1/64 = 0,0315
     * B thắng: được cả hai cách đồng ý đáng tin hơn đứng đầu ở một cách.
     */
    public static List<UUID> fuse(List<List<UUID>> rankings, int limit) {
        Map<UUID, Double> scores = new HashMap<>();
        for (var ranking : rankings) {
            for (int rank = 0; rank < ranking.size(); rank++) {
                // rank đếm từ 0 nên +1 để ra hạng; merge cộng dồn khi đoạn có trong nhiều danh sách
                scores.merge(ranking.get(rank), 1.0 / (K + rank + 1), Double::sum);
            }
        }
        return scores.entrySet().stream()
                // bằng điểm thì xếp theo id, để cùng câu hỏi luôn ra cùng thứ tự
                .sorted(Map.Entry.<UUID, Double>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(limit)
                .map(Map.Entry::getKey)
                .toList();
    }

    /**
     * Lấy xen kẽ: hạng 1 của từng danh sách, rồi hạng 2... Dùng khi các danh sách đến từ
     * các câu hỏi khác nhau: một câu tìm ra toàn rác cũng không đẩy được kết quả tốt
     * của câu kia ra ngoài, điều mà fuse không bảo đảm.
     */
    public static List<UUID> interleave(List<List<UUID>> rankings, int limit) {
        int longest = rankings.stream().mapToInt(List::size).max().orElse(0);
        return IntStream.range(0, longest).boxed()
                .flatMap(rank -> rankings.stream().filter(ranking -> rank < ranking.size())
                        .map(ranking -> ranking.get(rank)))
                .distinct()
                .limit(limit)
                .toList();
    }
}
