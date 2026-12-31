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
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;

/**
 * Đo tìm kiếm trên bộ câu hỏi mẫu: đoạn đúng đứng đầu (top1) hoặc nằm trong 5 đoạn đầu
 * (top5). Chạy từ gốc project khi app đang chạy: java scripts/EvalSearch.java [url] [--rewrite]
 * --rewrite đo thêm bước viết lại câu hỏi, mỗi câu tốn một lượt gọi DeepSeek.
 */
public class EvalSearch {

    private static final Pattern CITATION = Pattern.compile("\"citation\":\"Điểm (\\p{L}) khoản (\\d+) Điều 7\"");

    public static void main(String[] args) throws Exception {
        useUtf8();
        var options = Arrays.asList(args);
        String base = options.stream().filter(arg -> arg.startsWith("http")).findFirst().orElse("http://localhost:8080");
        var token = new ProcessBuilder("java", "scripts/DevToken.java").start();
        String jwt = new String(token.getInputStream().readAllBytes(), StandardCharsets.UTF_8).strip();
        var modes = new ArrayList<>(List.of("VECTOR", "KEYWORD", "HYBRID"));
        if (options.contains("--rewrite")) {
            modes.add("HYBRID&rewrite=true");
        }
        for (String file : new String[] { "eval/cau-hoi-mau.tsv", "eval/cau-hoi-doi-thuong.tsv",
                "eval/cau-hoi-long-moi.tsv" }) {
            System.out.println(file);
            for (String mode : modes) {
                measure(file, base + "/api/v1/law/search?limit=5&mode=" + mode + "&q=", mode, jwt);
            }
        }
    }

    private static void measure(String file, String url, String mode, String jwt) throws Exception {
        var questions = Files.readAllLines(Path.of(file)).stream()
                .filter(line -> !line.isBlank() && !line.startsWith("#"))
                .map(line -> line.split("\t"))
                .toList();
        var client = HttpClient.newHttpClient();
        int top1 = 0, top5 = 0;
        var misses = new ArrayList<String>();
        // 4 câu một lúc cho nhanh; invokeAll vẫn trả kết quả theo đúng thứ tự
        try (var pool = Executors.newFixedThreadPool(4)) {
            var tasks = questions.stream().map(q -> (Callable<List<String>>) () -> search(client, url, jwt, q[0])).toList();
            var results = pool.invokeAll(tasks);
            for (int i = 0; i < questions.size(); i++) {
                var found = results.get(i).get();
                var expected = Arrays.asList(questions.get(i)[1].split("\\|"));
                top1 += !found.isEmpty() && expected.contains(found.getFirst()) ? 1 : 0;
                if (found.stream().anyMatch(expected::contains)) {
                    top5++;
                } else {
                    misses.add(questions.get(i)[0] + " (cần " + questions.get(i)[1] + ", ra " + found + ")");
                }
            }
        }
        System.out.printf("%-20s top1 %d/%d  top5 %d/%d%n", mode, top1, questions.size(), top5, questions.size());
        misses.forEach(miss -> System.out.println("    trượt: " + miss));
    }

    private static List<String> search(HttpClient client, String url, String jwt, String question) throws Exception {
        var response = client.send(HttpRequest.newBuilder(URI.create(url + URLEncoder.encode(question, StandardCharsets.UTF_8)))
                .header("Authorization", "Bearer " + jwt).build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() != 200) {
            throw new IllegalStateException("HTTP " + response.statusCode() + ": " + response.body());
        }
        return CITATION.matcher(response.body()).results().map(m -> m.group(2) + m.group(1)).toList();
    }

    /** Cửa sổ lệnh Windows mặc định không đọc UTF-8 nên tiếng Việt bị vỡ, phải đổi cả hai phía. */
    private static void useUtf8() throws Exception {
        if (System.getProperty("os.name").startsWith("Windows")) {
            new ProcessBuilder("cmd", "/c", "chcp 65001 >nul").inheritIO().start().waitFor();
        }
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8));
    }
}
