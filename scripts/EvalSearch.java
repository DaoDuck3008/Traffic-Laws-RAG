import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.regex.Pattern;

/**
 * Đo tìm kiếm trên bộ câu hỏi mẫu: đoạn đúng đứng đầu (top1) hoặc nằm trong 5 đoạn đầu
 * (top5). Chạy từ gốc project khi app đang chạy: java scripts/EvalSearch.java [url]
 */
public class EvalSearch {

    private static final Pattern CITATION = Pattern.compile("\"citation\":\"Điểm (\\p{L}) khoản (\\d+) Điều 7\"");

    public static void main(String[] args) throws Exception {
        useUtf8();
        String base = args.length > 0 ? args[0] : "http://localhost:8080";
        var token = new ProcessBuilder("java", "scripts/DevToken.java").start();
        String jwt = new String(token.getInputStream().readAllBytes(), StandardCharsets.UTF_8).strip();
        var questions = Files.readAllLines(Path.of("eval/cau-hoi-mau.tsv")).stream()
                .filter(line -> !line.isBlank() && !line.startsWith("#"))
                .map(line -> line.split("\t"))
                .toList();
        var client = HttpClient.newHttpClient();
        for (String mode : new String[] { "VECTOR", "KEYWORD", "HYBRID" }) {
            int top1 = 0, top5 = 0;
            var misses = new ArrayList<String>();
            for (var question : questions) {
                var url = base + "/api/v1/law/search?limit=5&mode=" + mode + "&q="
                        + URLEncoder.encode(question[0], StandardCharsets.UTF_8);
                var response = client.send(HttpRequest.newBuilder(URI.create(url))
                        .header("Authorization", "Bearer " + jwt).build(),
                        HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                if (response.statusCode() != 200) {
                    throw new IllegalStateException("HTTP " + response.statusCode() + ": " + response.body());
                }
                var found = CITATION.matcher(response.body()).results()
                        .map(m -> m.group(2) + m.group(1)).toList();
                var expected = Arrays.asList(question[1].split("\\|"));
                if (!found.isEmpty() && expected.contains(found.getFirst())) {
                    top1++;
                }
                if (found.stream().anyMatch(expected::contains)) {
                    top5++;
                } else {
                    misses.add(question[0] + " (cần " + question[1] + ", ra " + found + ")");
                }
            }
            System.out.printf("%-8s top1 %d/%d  top5 %d/%d%n", mode, top1, questions.size(), top5, questions.size());
            misses.forEach(miss -> System.out.println("    trượt: " + miss));
        }
    }

    /** Cửa sổ lệnh Windows mặc định không đọc UTF-8 nên tiếng Việt bị vỡ, phải đổi cả hai phía. */
    private static void useUtf8() throws Exception {
        if (System.getProperty("os.name").startsWith("Windows")) {
            new ProcessBuilder("cmd", "/c", "chcp 65001 >nul").inheritIO().start().waitFor();
        }
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8));
    }
}
