import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;

/**
 * Đo câu trả lời của DeepSeek trên bộ câu hỏi mẫu, mỗi lần chạy tốn khoảng 36 lượt gọi có
 * tính tiền. Chạy từ gốc project khi app đang chạy: java scripts/EvalAnswer.java [url]
 */
public class EvalAnswer {

    private static final Pattern CITATION = Pattern.compile("\"citation\":\"Điểm (\\p{L}) khoản (\\d+) Điều 7\"");
    private static final Pattern STATUS = Pattern.compile("\"status\":\"(\\w+)\"");
    private static final Pattern ANSWER = Pattern.compile("\"answer\":\"((?:[^\"\\\\]|\\\\.)*)\"");

    public static void main(String[] args) throws Exception {
        useUtf8();
        String base = args.length > 0 ? args[0] : "http://localhost:8080";
        var token = new ProcessBuilder("java", "scripts/DevToken.java").start();
        String jwt = new String(token.getInputStream().readAllBytes(), StandardCharsets.UTF_8).strip();
        var client = HttpClient.newHttpClient();
        var tasks = new ArrayList<Callable<String>>();
        for (String line : Files.readAllLines(Path.of("eval/cau-hoi-tra-loi.tsv"))) {
            if (!line.isBlank() && !line.startsWith("#")) {
                tasks.add(() -> check(client, base, jwt, line.split("\t", -1)));
            }
        }
        int passed = 0;
        // 4 câu một lúc cho nhanh mà không dồn quá nhiều vào Ollama
        try (var pool = Executors.newFixedThreadPool(4)) {
            for (var result : pool.invokeAll(tasks)) {
                System.out.println(result.get());
                passed += result.get().startsWith("ĐÚNG") ? 1 : 0;
            }
        }
        System.out.printf("%nĐúng %d/%d%n", passed, tasks.size());
    }

    private static String check(HttpClient client, String base, String jwt, String[] question) throws Exception {
        var response = client.send(HttpRequest.newBuilder(URI.create(base + "/api/v1/law/ask"))
                .header("Authorization", "Bearer " + jwt)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{\"question\":\"" + question[0] + "\"}")).build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() != 200) {
            return "LỖI   " + question[0] + " → HTTP " + response.statusCode() + " " + response.body();
        }
        String status = first(STATUS, response.body());
        String answer = first(ANSWER, response.body());
        var cited = CITATION.matcher(response.body()).results().map(m -> m.group(2) + m.group(1)).toList();
        var missing = new ArrayList<String>();
        var expected = Arrays.asList(question[1].split("\\|"));
        // "KHONG_BIET|7c": nói không biết hoặc trả lời đúng theo 7c đều được
        if (!(expected.contains("KHONG_BIET") && status.equals("NOT_FOUND"))) {
            if (cited.stream().noneMatch(expected::contains)) {
                missing.add("cần " + question[1]);
            }
            for (String part : question[2].split("\\|")) {
                if (!answer.contains(part)) {
                    missing.add(part);
                }
            }
        }
        return (missing.isEmpty() ? "ĐÚNG  " : "SAI   ") + question[0] + " → " + status + " " + cited
                + (missing.isEmpty() ? "" : "\n        thiếu: " + missing) + "\n        " + answer;
    }

    private static String first(Pattern pattern, String text) {
        var matcher = pattern.matcher(text);
        return matcher.find() ? matcher.group(1) : "";
    }

    /** Cửa sổ lệnh Windows mặc định không đọc UTF-8 nên tiếng Việt bị vỡ, phải đổi cả hai phía. */
    private static void useUtf8() throws Exception {
        if (System.getProperty("os.name").startsWith("Windows")) {
            new ProcessBuilder("cmd", "/c", "chcp 65001 >nul").inheritIO().start().waitFor();
        }
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8));
    }
}
