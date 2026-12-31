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
 * (top5). Chạy từ gốc project khi app đang chạy: java scripts/EvalSearch.java [url] [--rewrite] [tên bộ]
 * --rewrite đo thêm bước viết lại câu hỏi, mỗi câu tốn một lượt gọi DeepSeek.
 */
public class EvalSearch {

    // "Điểm c khoản 7 Điều 7" thành 7c, "Điểm b khoản 9 Điều 6" thành 6.9b, "Khoản 8 Điều 6" thành 6.k8
    private static final Pattern CITATION =
            Pattern.compile("\"citation\":\"(?:Điểm (\\p{L}) k|K)hoản (\\d+[a-zđ]?) Điều (\\d+)\"");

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
        for (String file : files(options, "eval/cau-hoi-mau.tsv", "eval/cau-hoi-doi-thuong.tsv",
                "eval/cau-hoi-long-moi.tsv", "eval/cau-hoi-o-to.tsv")) {
            System.out.println(file);
            for (String mode : modes) {
                measure(file, base + "/api/v1/law/search?limit=5&mode=" + mode, mode, jwt);
            }
        }
    }

    /**
     * Một câu cần hai loại xe được tính là hai lượt đo. Ba cách tìm thô được cho biết trước
     * loại xe để so được với các lần đo khi chưa có Điều 6; riêng rewrite=true phải tự nhận
     * loại xe như khi người dùng hỏi thật.
     */
    private static void measure(String file, String url, String mode, String jwt) throws Exception {
        var cases = Files.readAllLines(Path.of(file)).stream()
                .filter(line -> !line.isBlank() && !line.startsWith("#"))
                .map(line -> line.split("\t"))
                .flatMap(cells -> Arrays.stream(cells[1].split(" & ")).map(expected -> new String[] { cells[0], expected }))
                .toList();
        var client = HttpClient.newHttpClient();
        int top1 = 0, top5 = 0;
        var misses = new ArrayList<String>();
        // 4 câu một lúc cho nhanh; invokeAll vẫn trả kết quả theo đúng thứ tự
        try (var pool = Executors.newFixedThreadPool(4)) {
            var tasks = cases.stream().map(c -> (Callable<List<String>>) () -> {
                boolean car = c[1].startsWith("6.");
                var filter = mode.contains("rewrite") ? "" : "&subject=" + (car ? "O_TO" : "XE_MAY");
                // rewrite trả về cả hai loại xe: chỉ xét thứ hạng trong loại xe của đáp án
                return search(client, url + filter + "&q=", jwt, c[0]).stream()
                        .filter(key -> key.startsWith("6.") == car).toList();
            }).toList();
            var results = pool.invokeAll(tasks);
            for (int i = 0; i < cases.size(); i++) {
                var found = results.get(i).get();
                var expected = Arrays.asList(cases.get(i)[1].split("\\|"));
                top1 += !found.isEmpty() && expected.contains(found.getFirst()) ? 1 : 0;
                if (found.stream().anyMatch(expected::contains)) {
                    top5++;
                } else {
                    misses.add(cases.get(i)[0] + " (cần " + cases.get(i)[1] + ", ra " + found + ")");
                }
            }
        }
        System.out.printf("%-20s top1 %d/%d  top5 %d/%d%n", mode, top1, cases.size(), top5, cases.size());
        misses.forEach(miss -> System.out.println("    trượt: " + miss));
    }

    private static List<String> keys(String body) {
        return CITATION.matcher(body).results()
                .map(m -> (m.group(3).equals("7") ? "" : m.group(3) + ".")
                        + (m.group(1) == null ? "k" + m.group(2) : m.group(2) + m.group(1)))
                .toList();
    }

    private static List<String> search(HttpClient client, String url, String jwt, String question) throws Exception {
        var response = client.send(HttpRequest.newBuilder(URI.create(url + URLEncoder.encode(question, StandardCharsets.UTF_8)))
                .header("Authorization", "Bearer " + jwt).build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() != 200) {
            throw new IllegalStateException("HTTP " + response.statusCode() + ": " + response.body());
        }
        return keys(response.body());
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
