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
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;

/**
 * Đo câu trả lời của DeepSeek trên bộ câu hỏi mẫu, mỗi lần chạy tốn khoảng 68 lượt gọi có
 * tính tiền. Chạy từ gốc project khi app đang chạy: java scripts/EvalAnswer.java [url] [tên bộ]
 */
public class EvalAnswer {

    // "Điểm c khoản 7 Điều 7" thành 7c, "Điểm b khoản 9 Điều 6" thành 6.9b, "Khoản 8 Điều 6" thành 6.k8
    private static final Pattern CITATION =
            Pattern.compile("\"citation\":\"(?:Điểm (\\p{L}) k|K)hoản (\\d+[a-zđ]?) Điều (\\d+)\"");
    private static final Pattern CITED_IN_TEXT = Pattern.compile("(?:điểm [a-zđ] )?khoản \\d+[a-zđ]? điều \\d+");
    private static final Pattern STATUS = Pattern.compile("\"status\":\"(\\w+)\"");
    private static final Pattern ANSWER = Pattern.compile("\"answer\":\"((?:[^\"\\\\]|\\\\.)*)\"");

    public static void main(String[] args) throws Exception {
        useUtf8();
        var options = Arrays.asList(args);
        String base = options.stream().filter(arg -> arg.startsWith("http")).findFirst().orElse("http://localhost:8080");
        var token = new ProcessBuilder("java", "scripts/DevToken.java").start();
        String jwt = new String(token.getInputStream().readAllBytes(), StandardCharsets.UTF_8).strip();
        var client = HttpClient.newHttpClient();
        var tasks = new ArrayList<Callable<String>>();
        for (String file : files(options, "eval/cau-hoi-tra-loi.tsv", "eval/cau-hoi-o-to.tsv")) {
            for (String line : Files.readAllLines(Path.of(file))) {
                if (!line.isBlank() && !line.startsWith("#")) {
                    tasks.add(() -> check(client, base, jwt, line.split("\t", -1)));
                }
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
        var cited = keys(response.body());
        var missing = new ArrayList<String>();
        // "KHONG_BIET|7c": nói không biết hoặc trả lời đúng theo 7c đều được
        if (!(question[1].contains("KHONG_BIET") && status.equals("NOT_FOUND"))) {
            // "6.9b & 7c": phải trích cả hai
            for (String group : question[1].split(" & ")) {
                if (cited.stream().noneMatch(Arrays.asList(group.split("\\|"))::contains)) {
                    missing.add("cần " + group);
                }
            }
            for (String part : question[2].split("\\|")) {
                if (!answer.contains(part)) {
                    missing.add(part);
                }
            }
        }
        // căn cứ viết trong lời văn cũng phải nằm trong danh sách nguồn
        CITED_IN_TEXT.matcher(answer.toLowerCase()).results()
                .map(m -> m.group())
                .filter(text -> !response.body().toLowerCase().contains("\"citation\":\"" + text + "\""))
                .distinct()
                .forEach(text -> missing.add("căn cứ sai: " + text));
        return (missing.isEmpty() ? "ĐÚNG  " : "SAI   ") + question[0] + " → " + status + " " + cited
                + (missing.isEmpty() ? "" : "\n        lỗi: " + missing)
                + "\n        " + answer.replace("\\n", "\n        ");
    }

    private static List<String> keys(String body) {
        return CITATION.matcher(body).results()
                .map(m -> (m.group(3).equals("7") ? "" : m.group(3) + ".")
                        + (m.group(1) == null ? "k" + m.group(2) : m.group(2) + m.group(1)))
                .toList();
    }

    private static String first(Pattern pattern, String text) {
        var matcher = pattern.matcher(text);
        return matcher.find() ? matcher.group(1) : "";
    }

    /** Không nêu tên bộ thì đo tất cả; nêu "o-to" thì chỉ đo file có chữ đó trong tên. */
    private static List<String> files(List<String> options, String... all) {
        var names = options.stream().filter(arg -> !arg.startsWith("http") && !arg.startsWith("--")).toList();
        var chosen = Arrays.stream(all).filter(file -> names.isEmpty() || names.stream().anyMatch(file::contains)).toList();
        if (chosen.isEmpty()) {
            throw new IllegalArgumentException("Không có bộ câu hỏi nào khớp " + names);
        }
        return chosen;
    }

    /** Cửa sổ lệnh Windows mặc định không đọc UTF-8 nên tiếng Việt bị vỡ, phải đổi cả hai phía. */
    private static void useUtf8() throws Exception {
        if (System.getProperty("os.name").startsWith("Windows")) {
            var current = new ProcessBuilder("cmd", "/c", "chcp").redirectInput(ProcessBuilder.Redirect.INHERIT).start();
            var before = new String(current.getInputStream().readAllBytes()).replaceAll("\\D", "");
            chcp("65001");
            // trả lại như cũ khi xong: bảng mã là của cả cửa sổ, để lại thì gõ lệnh sau có thể bị lỗi hiển thị
            Runtime.getRuntime().addShutdownHook(new Thread(() -> chcp(before)));
        }
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8));
    }

    private static void chcp(String codePage) {
        try {
            new ProcessBuilder("cmd", "/c", "chcp " + codePage + " >nul").inheritIO().start().waitFor();
        } catch (Exception e) {
            // chỉ ảnh hưởng hiển thị, không đáng làm hỏng kết quả đo
        }
    }
}
